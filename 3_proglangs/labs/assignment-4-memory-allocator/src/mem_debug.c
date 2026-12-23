#include <stdarg.h>
#include <stddef.h>
#include <stdio.h>

#include "mem.h"
#include "mem_internals.h"

static void print_debug(FILE* f, const char* format, ...) {
  va_list args;
  va_start(args, format);
  vfprintf(f, format, args);
  va_end(args);
}

void debug_struct_info(FILE* f, const void* address) {
  const struct block_header* const header = address;
  print_debug(f, "%10p %10zu %8s   ", address, header->capacity.bytes, header->is_free ? "free" : "taken");
  for (size_t i = 0; i < DEBUG_FIRST_BYTES && i < header->capacity.bytes; ++i) {
    print_debug(f, "%hhX", header->contents[i]);
  }
  fputc('\n', f);
}

void debug_heap(FILE* f, const void* ptr) {
  fputs(" --- Heap ---\n", f);
  print_debug(f, "%10s %10s %8s %10s\n", "start", "capacity", "status", "contents");
  for (const struct block_header* header = ptr; header != NULL; header = header->next) {
    debug_struct_info(f, header);
  }
}
