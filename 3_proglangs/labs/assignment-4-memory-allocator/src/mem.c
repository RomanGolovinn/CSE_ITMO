#define _DEFAULT_SOURCE

#include <assert.h>
#include <stdio.h>
#include <stdlib.h>
#include <unistd.h>

#include "mem_internals.h"
#include "mem.h"
#include "util.h"

void debug_block(struct block_header* b, const char* fmt, ... );
void debug(const char* fmt, ... );

extern inline block_size size_from_capacity( block_capacity cap );
extern inline block_capacity capacity_from_size( block_size sz );

static bool block_is_big_enough( size_t query, struct block_header* block ) { return block->capacity.bytes >= query; }

static void block_init( void* restrict addr, block_size block_sz, void* restrict next ) {
  *((struct block_header*)addr) = (struct block_header) {
    .next = next,
    .capacity = capacity_from_size(block_sz),
    .is_free = true
  };
}

static size_t region_actual_size( size_t query ) {
  const size_t page_size = (size_t) getpagesize();
  const size_t size = size_max(query, REGION_MIN_SIZE);
  const size_t remainder = size % page_size;
  const size_t padding = remainder == 0 ? 0 : page_size - remainder;
  if (size > SIZE_MAX - padding) return 0;
  return size + padding;
}

extern inline bool region_is_invalid( const struct region* r );



static void* map_pages(void const* addr, size_t length, int additional_flags) {
  return mmap( (void*) addr, length, PROT_READ | PROT_WRITE, MAP_PRIVATE | MAP_ANONYMOUS | additional_flags , -1, 0 );
}

static struct region alloc_region  ( void const * addr, size_t query ) {
  const size_t header_size = offsetof(struct block_header, contents);
  if (query > SIZE_MAX - header_size) return REGION_INVALID;

  const size_t length = region_actual_size(query + header_size);
  if (length == 0) return REGION_INVALID;

  void* mapped = map_pages(addr, length, MAP_FIXED_NOREPLACE);
  if (mapped == MAP_FAILED) mapped = map_pages(addr, length, 0);
  if (mapped == MAP_FAILED) return REGION_INVALID;

  block_init(mapped, (block_size) {length}, NULL);
  return (struct region) {.addr = mapped, .size = length, .extends = mapped == addr};
}

static struct block_header* heap_head;

void* heap_init(size_t initial) {
  const struct region region = alloc_region(HEAP_START, initial);
  if (region_is_invalid(&region)) return NULL;

  heap_head = region.addr;
  return heap_head;
}

#define BLOCK_MIN_CAPACITY (2 * BLOCK_ALIGN)

static size_t aligned_capacity(size_t query) {
  const size_t capacity = size_max(query, BLOCK_MIN_CAPACITY);
  const size_t remainder = capacity % BLOCK_ALIGN;
  const size_t padding = remainder == 0 ? 0 : BLOCK_ALIGN - remainder;
  if (capacity > SIZE_MAX - padding) return 0;
  return capacity + padding;
}

static bool block_splittable(struct block_header const* block, size_t capacity) {
  if (!block->is_free || block->capacity.bytes < capacity) return false;

  const size_t min_tail_size = offsetof(struct block_header, contents) + BLOCK_MIN_CAPACITY;
  return block->capacity.bytes - capacity >= min_tail_size;
}

static bool split_if_too_big( struct block_header* block, size_t query ) {
  const size_t capacity = aligned_capacity(query);
  if (capacity == 0 || !block_splittable(block, capacity)) return false;

  struct block_header* const tail = (void*) (block->contents + capacity);
  block_init(tail, (block_size) {block->capacity.bytes - capacity}, block->next);
  block->capacity.bytes = capacity;
  block->next = tail;
  return true;
}

static void* block_after( struct block_header const* block )              {
  return  (void*) (block->contents + block->capacity.bytes);
}
static bool blocks_continuous (
                               struct block_header const* fst,
                               struct block_header const* snd ) {
  return (void*)snd == block_after(fst);
}

void heap_term(void) {
  while (heap_head != NULL) {
    struct block_header* const start = heap_head;
    size_t length = size_from_capacity(start->capacity).bytes;
    while (heap_head->next != NULL && blocks_continuous(heap_head, heap_head->next)) {
      heap_head = heap_head->next;
      length += size_from_capacity(heap_head->capacity).bytes;
    }
    heap_head = heap_head->next;
    munmap(start, length);
  }
}

static bool mergeable(struct block_header const* restrict fst, struct block_header const* restrict snd) {
  return fst->is_free && snd->is_free && blocks_continuous( fst, snd ) ;
}

static bool try_merge_with_next( struct block_header* block ) {
  const struct block_header* const next = block->next;
  if (next == NULL || !mergeable(block, next)) return false;

  block->capacity.bytes += size_from_capacity(next->capacity).bytes;
  block->next = next->next;
  return true;
}

static void merge_free_neighbors(struct block_header* block) {
  while (try_merge_with_next(block)) {
  }
}

struct block_search_result {
  enum {BSR_FOUND_GOOD_BLOCK, BSR_REACHED_END_NOT_FOUND, BSR_CORRUPTED} type;
  struct block_header* block;
};

static struct block_search_result find_good_or_last(struct block_header* restrict block, size_t sz) {
  if (block == NULL) return (struct block_search_result) {BSR_CORRUPTED, NULL};

  for (;;) {
    if (block->is_free) {
      merge_free_neighbors(block);
      if (block_is_big_enough(sz, block)) {
        return (struct block_search_result) {BSR_FOUND_GOOD_BLOCK, block};
      }
    }
    if (block->next == NULL) {
      return (struct block_search_result) {BSR_REACHED_END_NOT_FOUND, block};
    }
    block = block->next;
  }
}

static struct block_search_result try_memalloc_existing(size_t query, struct block_header* block) {
  const size_t capacity = aligned_capacity(query);
  if (capacity == 0) return (struct block_search_result) {BSR_CORRUPTED, NULL};

  const struct block_search_result result = find_good_or_last(block, capacity);
  if (result.type == BSR_FOUND_GOOD_BLOCK) {
    split_if_too_big(result.block, capacity);
    result.block->is_free = false;
  }
  return result;
}

static struct block_header* grow_heap(struct block_header* restrict last, size_t query) {
  const struct region region = alloc_region(block_after(last), query);
  if (region_is_invalid(&region)) return NULL;

  last->next = region.addr;
  return try_merge_with_next(last) ? last : last->next;
}

static struct block_header* memalloc(size_t query, struct block_header* heap_start) {
  struct block_search_result result = try_memalloc_existing(query, heap_start);
  if (result.type == BSR_REACHED_END_NOT_FOUND) {
    struct block_header* const block = grow_heap(result.block, query);
    if (block == NULL) return NULL;
    result = try_memalloc_existing(query, block);
  }
  return result.type == BSR_FOUND_GOOD_BLOCK ? result.block : NULL;
}

void* _malloc(size_t query) {
  struct block_header* const block = memalloc(query, heap_head);
  return block == NULL ? NULL : block->contents;
}

static struct block_header* block_get_header(void* contents) {
  return (struct block_header*) (((uint8_t*)contents)-offsetof(struct block_header, contents));
}

void _free(void* mem) {
  if (mem == NULL) return;
  struct block_header* const header = block_get_header(mem);
  header->is_free = true;
  merge_free_neighbors(header);
}
