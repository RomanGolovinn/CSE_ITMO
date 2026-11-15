    .text
    .org     0x88

_start:
    movea.l  stack_top, A7
    movea.l  (A7), A7
    movea.l  input_addr, A0
    movea.l  (A0), A0
    movea.l  output_addr, A1
    movea.l  (A1), A1

    move.l   (A0), D0
    bmi      input_error

    jsr      rle_compress
    jmp      program_exit

input_error:
    movea.l  error_value, A4
    move.l   (A4), (A1)

program_exit:
    halt

rle_compress:
    movea.l  output_buffer, A2
    movea.l  output_buffer, A3

    movea.l  const_zero, A4
    move.l   (A4), D3
    move.l   (A4), D4
    move.l   (A4), D5
    move.l   (A4), D7

    cmp.l    (A4), D0
    beq      rle_compress__write_result

    jsr      read_next_byte
    movea.l  const_one, A4
    move.l   (A4), D2

rle_compress__scan:
    movea.l  const_zero, A4
    cmp.l    (A4), D0
    beq      rle_compress__last_run

    move.l   D1, -(A7)
    jsr      read_next_byte
    cmp.l    (A7), D1
    bne      rle_compress__new_run

    move.l   (A7)+, D1
    movea.l  max_run_length, A4
    cmp.l    (A4), D2
    beq      rle_compress__split_run

    movea.l  const_one, A4
    add.l    (A4), D2
    jmp      rle_compress__scan

rle_compress__split_run:
    jsr      emit_pair
    movea.l  const_one, A4
    move.l   (A4), D2
    jmp      rle_compress__scan

rle_compress__new_run:
    movea.l  saved_next_byte, A4
    move.l   D1, (A4)
    move.l   (A7)+, D1
    jsr      emit_pair
    movea.l  saved_next_byte, A4
    move.l   (A4), D1
    movea.l  const_one, A4
    move.l   (A4), D2
    jmp      rle_compress__scan

rle_compress__last_run:
    jsr      emit_pair
    jsr      flush_output_word

rle_compress__write_result:
    move.l   D5, (A1)

    move.l   D5, D0
    movea.l  const_three, A4
    add.l    (A4), D0
    movea.l  const_four, A4
    div.l    (A4), D0

rle_compress__write_words:
    movea.l  const_zero, A4
    cmp.l    (A4), D0
    beq      rle_compress__return
    move.l   (A3)+, (A1)
    movea.l  const_one, A4
    sub.l    (A4), D0
    jmp      rle_compress__write_words

rle_compress__return:
    rts

read_next_byte:
    move.l   D2, -(A7)

    movea.l  const_zero, A4
    cmp.l    (A4), D7
    bne      read_next_byte__extract

    move.l   (A0), D6
    movea.l  const_four, A4
    move.l   (A4), D7

read_next_byte__extract:
    move.l   D6, D1
    movea.l  const_twenty_four, A4
    move.l   (A4), D2
    lsr.l    D2, D1
    movea.l  byte_mask, A4
    and.l    (A4), D1

    movea.l  const_eight, A4
    move.l   (A4), D2
    lsl.l    D2, D6

    movea.l  const_one, A4
    sub.l    (A4), D7
    sub.l    (A4), D0

    move.l   (A7)+, D2
    rts

emit_pair:
    move.l   D1, -(A7)
    move.l   D2, D1
    jsr      emit_byte
    move.l   (A7)+, D1
    jsr      emit_byte

    movea.l  const_two, A4
    add.l    (A4), D5
    rts

emit_byte:
    move.l   D2, -(A7)

    movea.l  const_eight, A4
    move.l   (A4), D2
    lsl.l    D2, D3
    movea.l  byte_mask, A4
    and.l    (A4), D1
    or.l     D1, D3

    movea.l  const_one, A4
    add.l    (A4), D4
    movea.l  const_four, A4
    cmp.l    (A4), D4
    bne      emit_byte__return

    move.l   D3, (A2)+
    movea.l  const_zero, A4
    move.l   (A4), D3
    move.l   (A4), D4

emit_byte__return:
    move.l   (A7)+, D2
    rts

flush_output_word:
    move.l   D2, -(A7)

flush_output_word__pad:
    movea.l  const_zero, A4
    cmp.l    (A4), D4
    beq      flush_output_word__return
    movea.l  const_four, A4
    cmp.l    (A4), D4
    beq      flush_output_word__store

    movea.l  const_eight, A4
    move.l   (A4), D2
    lsl.l    D2, D3
    movea.l  const_one, A4
    add.l    (A4), D4
    jmp      flush_output_word__pad

flush_output_word__store:
    move.l   D3, (A2)+
    movea.l  const_zero, A4
    move.l   (A4), D3
    move.l   (A4), D4

flush_output_word__return:
    move.l   (A7)+, D2
    rts

    .data

input_addr:      .word  0x80
output_addr:     .word  0x84
stack_top:       .word  0xFFFC
error_value:     .word  -1

const_zero:      .word  0
const_one:       .word  1
const_two:       .word  2
const_three:     .word  3
const_four:      .word  4
const_eight:     .word  8
const_twenty_four: .word  24
byte_mask:       .word  0xFF
max_run_length:  .word  255

saved_next_byte: .word  0
output_buffer:   .word  0
