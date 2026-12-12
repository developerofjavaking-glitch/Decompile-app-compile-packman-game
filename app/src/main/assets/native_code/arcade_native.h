#ifndef ARCADE_NATIVE_H
#define ARCADE_NATIVE_H

#ifdef __cplusplus
extern "C" {
#endif

typedef struct {
    float x;
    float y;
    float vx;
    float vy;
} Vec2;

typedef struct {
    int score;
    int best_score;
    int game_over;
} ArcadeScoreState;

/* C99 Game Step Functions */
void flappy_reset(float start_y);
int flappy_step(float dt, int flap_pressed);

void runner_reset(void);
int runner_step(float dt, int jump_pressed, int slide_pressed);

int tictactoe_best_move(const int board[9], int ai_mark);
int tictactoe_check_winner(const int board[9]);

#ifdef __cplusplus
}
#endif

#endif /* ARCADE_NATIVE_H */
