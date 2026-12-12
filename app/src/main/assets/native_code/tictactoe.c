#include "arcade_native.h"

/* Simple C99 Tic-Tac-Toe Engine (0 = empty, 1 = X, 2 = O) */

static const int WIN_LINES[8][3] = {
    {0, 1, 2}, {3, 4, 5}, {6, 7, 8},
    {0, 3, 6}, {1, 4, 7}, {2, 5, 8},
    {0, 4, 8}, {2, 4, 6}
};

int tictactoe_check_winner(const int board[9]) {
    for (int i = 0; i < 8; i++) {
        int a = WIN_LINES[i][0];
        int b = WIN_LINES[i][1];
        int c = WIN_LINES[i][2];
        if (board[a] != 0 && board[a] == board[b] && board[b] == board[c]) {
            return board[a];
        }
    }
    return 0;
}

static int minimax(int board[9], int depth, int is_ai, int ai_mark, int human_mark) {
    int winner = tictactoe_check_winner(board);
    if (winner == ai_mark) return 10 - depth;
    if (winner == human_mark) return depth - 10;

    int empty_count = 0;
    for (int i = 0; i < 9; i++) {
        if (board[i] == 0) empty_count++;
    }
    if (empty_count == 0) return 0;

    int best = is_ai ? -100 : 100;
    for (int i = 0; i < 9; i++) {
        if (board[i] == 0) {
            board[i] = is_ai ? ai_mark : human_mark;
            int score = minimax(board, depth + 1, !is_ai, ai_mark, human_mark);
            board[i] = 0;
            if (is_ai && score > best) best = score;
            if (!is_ai && score < best) best = score;
        }
    }
    return best;
}

int tictactoe_best_move(const int input_board[9], int ai_mark) {
    int board[9];
    for (int i = 0; i < 9; i++) board[i] = input_board[i];

    int human_mark = (ai_mark == 2) ? 1 : 2;
    int best_score = -100;
    int best_cell = -1;

    for (int i = 0; i < 9; i++) {
        if (board[i] == 0) {
            board[i] = ai_mark;
            int score = minimax(board, 0, 0, ai_mark, human_mark);
            board[i] = 0;
            if (score > best_score) {
                best_score = score;
                best_cell = i;
            }
        }
    }
    return best_cell;
}
