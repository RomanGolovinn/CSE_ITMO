#define _DEFAULT_SOURCE

#include <stddef.h>
#include <stdint.h>
#include <stdio.h>
#include <sys/mman.h>

#include "mem.h"
#include "mem_internals.h"
#include "util.h"

static struct block_header* init_heap(void) {
  struct block_header* const heap = heap_init(0);
  if (heap == NULL) err("Heap initialization failed\n");
  return heap;
}

static uint8_t* allocate(size_t size) {
  uint8_t* const data = _malloc(size);
  if (data == NULL) err("Allocation of %zu bytes failed\n", size);
  if ((uintptr_t) data % BLOCK_ALIGN != 0) err("Unaligned allocation\n");
  return data;
}

static void test_allocation(void) {
  const struct block_header* const heap = init_heap();
  const size_t size = 37;
  uint8_t* const data = allocate(size);
  if (data != heap->contents || heap->is_free || heap->capacity.bytes < size) {
    err("Invalid first block\n");
  }
  for (size_t i = 0; i < size; ++i) data[i] = (uint8_t) i;
  uint8_t* const next = allocate(1);
  if (heap->next == NULL || next != heap->next->contents) err("Invalid split\n");
  next[0] = 0x5a;
  for (size_t i = 0; i < size; ++i) {
    if (data[i] != i) err("Invalid block contents\n");
  }
  _free(next);
  _free(data);
  heap_term();
}

static void test_free_one(void) {
  init_heap();
  uint8_t* const first = allocate(64);
  uint8_t* const middle = allocate(64);
  uint8_t* const last = allocate(64);
  first[63] = 1;
  last[0] = 2;

  _free(middle);
  uint8_t* const reused = allocate(64);
  if (reused != middle) err("Middle block was not reused\n");
  reused[0] = 0;
  reused[63] = 0;
  if (first[63] != 1 || last[0] != 2) err("Neighboring blocks changed\n");
  _free(last);
  _free(reused);
  _free(first);
  heap_term();
}

static void test_free_two(void) {
  const struct block_header* const heap = init_heap();
  uint8_t* const first = allocate(64);
  uint8_t* const second = allocate(64);
  uint8_t* const last = allocate(64);
  last[0] = 3;

  _free(second);
  _free(first);
  if (!heap->is_free || heap->capacity.bytes < 128) err("Free blocks did not merge\n");
  uint8_t* const merged = allocate(128);
  if (merged != first) err("Merged block was not reused\n");
  merged[127] = 0;
  if (last[0] != 3) err("Last block changed\n");
  _free(last);
  _free(merged);
  heap_term();
}

static void test_contiguous_growth(void) {
  const struct block_header* const heap = init_heap();
  const size_t size = heap->capacity.bytes + 1;
  uint8_t* const data = allocate(size);
  if (data != heap->contents || heap->capacity.bytes < size) err("Heap did not extend in place\n");
  data[size - 1] = 1;
  _free(data);
  heap_term();
}

static uint8_t* reserve_region(void* address) {
  uint8_t* const region = mmap(address, REGION_MIN_SIZE, PROT_READ | PROT_WRITE,
                               MAP_PRIVATE | MAP_ANONYMOUS | MAP_FIXED_NOREPLACE, -1, 0);
  if (region != address) err("Cannot reserve region at %p\n", address);
  return region;
}

static void release_region(void* address) {
  if (munmap(address, REGION_MIN_SIZE) != 0) err("Cannot release reserved memory\n");
}

static void test_disjoint_growth(void) {
  const struct block_header* const heap = init_heap();
  const size_t size = heap->capacity.bytes;
  uint8_t* const first = allocate(size);
  uint8_t* const guard = reserve_region(first + size);
  guard[0] = 0x5a;

  uint8_t* const second = allocate(size);
  if (heap->next == NULL || (void*) heap->next == guard || second != heap->next->contents) {
    err("Expected a separate heap region\n");
  }
  _free(second);
  _free(first);
  if (heap->next == NULL) err("Nonadjacent blocks merged\n");
  heap_term();
  if (guard[0] != 0x5a) err("Reserved memory changed\n");
  release_region(guard);
}

static void expect_allocation_failure(size_t size) {
  void* const data = _malloc(size);
  if (data != NULL) {
    _free(data);
    err("Unexpected allocation of %zu bytes\n", size);
  }
}

static void test_heap_lifecycle(void) {
  void* const original = init_heap();
  uint8_t* const data = allocate(1);
  data[0] = 42;
  expect_allocation_failure(SIZE_MAX);
  expect_allocation_failure(SIZE_MAX - BLOCK_ALIGN + 1);
  if (heap_init(SIZE_MAX) != NULL) err("Size overflow\n");
  if (data[0] != 42) err("Failed allocation changed live data\n");
  _free(data);

  struct block_header* const replacement = init_heap();
  uint8_t* const guard = reserve_region(original);
  guard[0] = 0x5a;
  uint8_t* const fresh = allocate(1);
  if (fresh != replacement->contents) err("Wrong active heap\n");
  _free(fresh);
  heap_term();
  heap_term();
  if (guard[0] != 0x5a) err("Old heap address was reused\n");
  release_region(guard);
  release_region(reserve_region(replacement));
  expect_allocation_failure(1);
}

int main(void) {
  test_allocation();
  test_free_one();
  test_free_two();
  test_contiguous_growth();
  test_disjoint_growth();
  test_heap_lifecycle();
  puts("All allocator tests passed");
  return 0;
}
