; ==========================================================
; PROJECT: INVENTRA COLLEGEASSET-VAULT
; MODULE : COA - COMPUTER ORGANIZATION AND ARCHITECTURE
; NASM 64-BIT LINUX  (on Windows: run inside WSL)
; CO1 + CO2 + CO3 + CO4
;
; Build:  nasm -f elf64 coa/coa_module.asm -o coa/coa_module.o
;         ld coa/coa_module.o -o coa/coa_module
; The fault codes in CO2 (1=Mouse 2=Keyboard 3=Display 4=Network)
; are the same codes the Java dashboard uses.
; ==========================================================

%macro PRINT 2
    mov rax, 1
    mov rdi, 1
    mov rsi, %1
    mov rdx, %2
    syscall
%endmacro

section .data

heading db 10,"===== INVENTRA COLLEGEASSET-VAULT =====",10
        db "COA MODULE - COMPUTER ORGANIZATION AND ARCHITECTURE",10
hlen equ $-heading

; ---------------- CO1 ----------------

c1 db 10,"===== CO1: 80386 ARCHITECTURE =====",10
c1len equ $-c1

regmsg db "Register operation (10+5-2): "
reglen equ $-regmsg

memmsg db "Memory value: "
memlen equ $-memmsg

flagmsg db "Comparison result: EQUAL",10
flaglen equ $-flagmsg

; ---------------- CO2 ----------------

c2 db 10,"===== CO2: FAULT DETECTION =====",10
c2len equ $-c2

faultprompt db "Enter Fault Code (1=Mouse, 2=Keyboard, 3=Display, 4=Network): "
fplen equ $-faultprompt

mousemsg db "Fault: Mouse",10
mlen equ $-mousemsg

keymsg db "Fault: Keyboard",10
klen equ $-keymsg

dispmsg db "Fault: Display",10
dlen equ $-dispmsg

netmsg db "Fault: Network",10
nlen equ $-netmsg

badmsg db "Invalid Fault Code",10
blen equ $-badmsg

statusmsg db "Asset Status Updated: FAULTY",10
stlen equ $-statusmsg

; ---------------- CO3 ----------------

c3 db 10,"===== CO3: COMPUTER ARITHMETIC =====",10
c3len equ $-c3

numprompt db "Enter two digits (0-9) separated by space: "
nplen equ $-numprompt

summsg db "Addition Result: "
sumlen equ $-summsg

mulmsg db "Shift-and-Add Multiplication: "
mulen equ $-mulmsg

divmsg db "Restoring Division Quotient: "
divlen equ $-divmsg

remmsg db "Division Remainder: "
remlen equ $-remmsg

zeromsg db "Division by zero is not allowed.",10
zerolen equ $-zeromsg

badnum db "Invalid input. Enter two digits from 0 to 9.",10
badnumlen equ $-badnum

; ---------------- CO4 ----------------

c4 db 10,"===== CO4: CONTROL SIGNALS AND PIPELINING =====",10
c4len equ $-c4

typeprompt db "Instruction Type (1=ADD, 2=LOAD, 3=STORE): "
tplen equ $-typeprompt

addcontrol db "ADD: RegWrite=1 MemRead=0 MemWrite=0 ALU=ADD",10
aclen equ $-addcontrol

loadcontrol db "LOAD: RegWrite=1 MemRead=1 MemWrite=0 ALU=READ",10
lclen equ $-loadcontrol

storecontrol db "STORE: RegWrite=0 MemRead=0 MemWrite=1 ALU=WRITE",10
sclen equ $-storecontrol

countprompt db "Enter number of instructions (1-9): "
cplen equ $-countprompt

pipemsg db "Pipeline Stages: IF -> ID -> EX -> MEM -> WB",10
pipelen equ $-pipemsg

cyclemsg db "Total Pipeline Clock Cycles: "
cylen equ $-cyclemsg

invalidtype db "Invalid Instruction Type",10
itlen equ $-invalidtype

invalidcount db "Invalid Instruction Count",10
iclen equ $-invalidcount

newline db 10

section .bss

input resb 64
number_a resq 1
number_b resq 1
sum resq 1
product resq 1
quotient resq 1
remainder resq 1
asset_status resb 1
cycles resq 1
output resb 32

section .text
global _start

_start:

    PRINT heading, hlen

; ==========================================================
; CO1: 80386 ARCHITECTURE AND INSTRUCTION SET
; ==========================================================

    PRINT c1, c1len

    mov eax, 10
    mov ebx, 5
    add eax, ebx
    sub eax, 2

    mov [sum], rax

    PRINT regmsg, reglen
    mov rax, [sum]
    call print_num

    mov dword [number_a], 25
    mov ecx, [number_a]

    PRINT memmsg, memlen
    mov rax, rcx
    call print_num

    mov eax, dword [sum]
    cmp eax, 13
    jne co1_end

    PRINT flagmsg, flaglen

co1_end:

; ==========================================================
; CO2: HARDWARE FAULT DETECTION
; ==========================================================

    PRINT c2, c2len
    PRINT faultprompt, fplen

    call read_input
    mov al, [input]

; only a single character is a valid fault code ("12" is rejected)
    cmp byte [input+1], 0
    jne fault_bad

    cmp al, '1'
    je mouse_fault

    cmp al, '2'
    je keyboard_fault

    cmp al, '3'
    je display_fault

    cmp al, '4'
    je network_fault

fault_bad:
    PRINT badmsg, blen
    jmp co2_end

mouse_fault:
    PRINT mousemsg, mlen
    jmp update_status

keyboard_fault:
    PRINT keymsg, klen
    jmp update_status

display_fault:
    PRINT dispmsg, dlen
    jmp update_status

network_fault:
    PRINT netmsg, nlen

update_status:
    mov byte [asset_status], 1
    PRINT statusmsg, stlen

co2_end:

; ==========================================================
; CO3: COMPUTER ARITHMETIC
; ADDITION, MULTIPLICATION AND DIVISION
; ==========================================================

    PRINT c3, c3len
    PRINT numprompt, nplen

    call read_input

; Read first digit

    lea rsi, [input]

skip_first:
    mov al, [rsi]

    cmp al, ' '
    je next_first

    cmp al, 9
    je next_first

    jmp check_first

next_first:
    inc rsi
    jmp skip_first

check_first:
    cmp al, '0'
    jb invalid_number

    cmp al, '9'
    ja invalid_number

    sub al, '0'
    movzx rax, al
    mov [number_a], rax

    inc rsi

; Skip separator and find second digit

skip_second:
    mov al, [rsi]

    cmp al, ' '
    je next_second

    cmp al, 9
    je next_second

    cmp al, ','
    je next_second

    jmp check_second

next_second:
    inc rsi
    jmp skip_second

check_second:
    cmp al, '0'
    jb invalid_number

    cmp al, '9'
    ja invalid_number

    sub al, '0'
    movzx rax, al
    mov [number_b], rax

; ---------- ADDITION ----------

    mov rax, [number_a]
    add rax, [number_b]
    mov [sum], rax

    PRINT summsg, sumlen
    mov rax, [sum]
    call print_num

; ---------- SHIFT AND ADD MULTIPLICATION ----------

    mov r8, [number_a]
    mov r9, [number_b]
    xor r10, r10

multiply_loop:
    cmp r9, 0
    je multiplication_done

    test r9, 1
    jz skip_add

    add r10, r8

skip_add:
    shl r8, 1
    shr r9, 1

    jmp multiply_loop

multiplication_done:

    mov [product], r10

    PRINT mulmsg, mulen
    mov rax, [product]
    call print_num

; ---------- RESTORING DIVISION ----------

    mov rbx, [number_b]

    cmp rbx, 0
    je division_zero

    mov r14, [number_a]

    xor r12, r12
    xor r13, r13

; Process four bits from bit 3 to bit 0

    mov rcx, 3

division_loop:

    mov rdx, r14
    shr rdx, cl
    and rdx, 1

    shl r13, 1
    or r13, rdx

    cmp r13, rbx
    jb restore_remainder

    sub r13, rbx
    bts r12, rcx

restore_remainder:

    dec rcx
    jns division_loop

    mov [quotient], r12
    mov [remainder], r13

    PRINT divmsg, divlen
    mov rax, [quotient]
    call print_num

    PRINT remmsg, remlen
    mov rax, [remainder]
    call print_num

    jmp co3_end

division_zero:
    PRINT zeromsg, zerolen
    jmp co3_end

invalid_number:
    PRINT badnum, badnumlen
    jmp co3_end

co3_end:

; ==========================================================
; CO4: CONTROL SIGNALS AND PIPELINING
; ==========================================================

    PRINT c4, c4len
    PRINT typeprompt, tplen

    call read_input
    mov al, [input]

    cmp byte [input+1], 0
    jne type_bad

    cmp al, '1'
    je decode_add

    cmp al, '2'
    je decode_load

    cmp al, '3'
    je decode_store

type_bad:
    PRINT invalidtype, itlen
    jmp program_exit

decode_add:
    PRINT addcontrol, aclen
    jmp pipeline_start

decode_load:
    PRINT loadcontrol, lclen
    jmp pipeline_start

decode_store:
    PRINT storecontrol, sclen

pipeline_start:

    PRINT countprompt, cplen

    call read_input
    mov al, [input]

    cmp byte [input+1], 0
    jne bad_count

    cmp al, '1'
    jb bad_count

    cmp al, '9'
    ja bad_count

    sub al, '0'
    movzx rax, al

; Five stages: IF, ID, EX, MEM, WB
; Total cycles = N + (5 - 1) = N + 4

    add rax, 4
    mov [cycles], rax

    PRINT pipemsg, pipelen

    PRINT cyclemsg, cylen

    mov rax, [cycles]
    call print_num

    jmp program_exit

bad_count:
    PRINT invalidcount, iclen

; ==========================================================
; EXIT
; ==========================================================

program_exit:

    mov rax, 60
    xor rdi, rdi
    syscall

; ==========================================================
; FUNCTION: READ INPUT LINE
; Handles spaces, blank lines and CR/LF.
; A line longer than 63 characters is cut and the rest of
; the line is discarded, so it cannot leak into the next prompt.
; ==========================================================

read_input:

    lea r8, [input]
    xor r9, r9

read_char:

    mov rax, 0
    mov rdi, 0
    mov rsi, r8
    mov rdx, 1
    syscall

    cmp rax, 1
    jne finish_input

    mov al, [r8]

    cmp al, 10
    je check_empty_line

    cmp al, 13
    je check_empty_line

    inc r8
    inc r9

    cmp r9, 63
    jb read_char

drain_line:
    mov rax, 0
    mov rdi, 0
    mov rsi, r8
    mov rdx, 1
    syscall

    cmp rax, 1
    jne finish_input

    cmp byte [r8], 10
    jne drain_line

    jmp finish_input

check_empty_line:
    cmp r9, 0
    je read_char

finish_input:
    mov byte [r8], 0
    ret

; ==========================================================
; FUNCTION: PRINT UNSIGNED NUMBER
; Input: RAX
; ==========================================================

print_num:

    push rbx
    push rcx
    push rdx
    push rsi
    push rdi

    mov rbx, 10
    lea rsi, [output+31]
    xor rcx, rcx

    test rax, rax
    jnz convert_number

    dec rsi
    mov byte [rsi], '0'
    mov rcx, 1

    jmp display_number

convert_number:

    xor rdx, rdx
    div rbx

    add dl, '0'

    dec rsi
    mov [rsi], dl

    inc rcx

    test rax, rax
    jnz convert_number

display_number:

    mov rdx, rcx
    mov rax, 1
    mov rdi, 1
    syscall

    PRINT newline, 1

    pop rdi
    pop rsi
    pop rdx
    pop rcx
    pop rbx

    ret
