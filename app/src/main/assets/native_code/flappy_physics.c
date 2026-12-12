#include "arcade_native.h"

/* Simple C99 Flappy Bird Physics & Pipe Collision */

typedef struct {
    float x;
    float gap_y;
    float gap_half;
    int passed;
} Pipe;

static float bird_y = 0.45f;
static float bird_vel = 0.0f;
static int flappy_score = 0;
static Pipe pipes[2];

void flappy_reset(float start_y) {
    bird_y = start_y;
    bird_vel = 0.0f;
    flappy_score = 0;
    pipes[0] = (Pipe){1.15f, 0.45f, 0.14f, 0};
    pipes[1] = (Pipe){1.72f, 0.52f, 0.14f, 0};
}

int flappy_step(float dt, int flap_pressed) {
    const float gravity = 1.65f;
    const float bird_x = 0.28f;
    const float bird_r = 0.032f;
    const float pipe_w = 0.11f;

    if (flap_pressed) {
        bird_vel = -0.58f;
    }

    bird_vel += gravity * dt;
    bird_y += bird_vel * dt;

    if (bird_y + bird_r >= 0.88f || bird_y - bird_r <= 0.02f) {
        return 1; /* Crashed */
    }

    for (int i = 0; i < 2; i++) {
        pipes[i].x -= 0.44f * dt;
        if (!pipes[i].passed && pipes[i].x + pipe_w < bird_x) {
            pipes[i].passed = 1;
            flappy_score++;
        }
        if (pipes[i].x + pipe_w < -0.15f) {
            pipes[i].x += 1.14f;
            pipes[i].passed = 0;
        }
        if (bird_x + bird_r > pipes[i].x && bird_x - bird_r < pipes[i].x + pipe_w) {
            if (bird_y - bird_r < pipes[i].gap_y - pipes[i].gap_half ||
                bird_y + bird_r > pipes[i].gap_y + pipes[i].gap_half) {
                return 1; /* Hit pipe */
            }
        }
    }
    return 0; /* Still flying */
}
