#include <stddef.h>
#include <stdio.h>
#include <stdlib.h>

#include "util.h"

_Noreturn void err(const char* msg) {
  fputs(msg, stderr);
  abort();
}

extern inline size_t size_max( size_t x, size_t y );
