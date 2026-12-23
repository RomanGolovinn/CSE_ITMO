#define _GNU_SOURCE

#include <stddef.h>
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>

#include "mem.h"
#include "mem_internals.h"

static void print_byte(FILE* f, uint8_t byte) {
  const char digits[] = "0123456789ABCDEF";
  if (byte >= 16) fputc(digits[byte / 16], f);
  fputc(digits[byte % 16], f);
}

void debug_struct_info(FILE* f, const void* address) {
  const struct block_header* const header = address;
  char* prefix;
  if (asprintf(&prefix, "%10p %10zu %8s   ", (void*) address, header->capacity.bytes,
               header->is_free ? "free" : "taken") < 0) return;
  fputs(prefix, f);
  free(prefix);
  for (size_t i = 0; i < DEBUG_FIRST_BYTES && i < header->capacity.bytes; ++i) {
    print_byte(f, header->contents[i]);
  }
  fputc('\n', f);
}

void debug_heap(FILE* f, const void* ptr) {
  fputs(" --- Heap ---\n", f);
  fputs("     start   capacity   status   contents\n", f);
  for (const struct block_header* header = ptr; header != NULL; header = header->next) {
    debug_struct_info(f, header);
  }
}
