#include "arcade_native.h"

/* Simple C99 Endless Runner Jump, Slide & Obstacle Loop */

static float player_y = 0.0f;
static float player_vy = 0.0f;
static int jumps_used = 0;
static float slide_timer = 0.0f;
static float obstacle_x = 1.1f;
static int runner_score = 0;

void runner_reset(void) {
    player_y = 0.0f;
    player_vy = 0.0f;
    jumps_used = 0;
    slide_timer = 0.0f;
    obstacle_x = 1.1f;
    runner_score = 0;
}

int runner_step(float dt, int jump_pressed, int slide_pressed) {
    if (jump_pressed && jumps_used < 2) {
        player_vy = (jumps_used == 0) ? 0.94f : 0.84f;
        jumps_used++;
        slide_timer = 0.0f;
    }

    if (slide_pressed) {
        slide_timer = 0.50f;
        if (player_y > 0.0f) player_vy = -0.95f;
    }

    player_vy -= 2.65f * dt;
    player_y += player_vy * dt;
    if (player_y <= 0.0f) {
        player_y = 0.0f;
        player_vy = 0.0f;
        jumps_used = 0;
    }

    if (slide_timer > 0.0f) {
        slide_timer -= dt;
    }

    obstacle_x -= 0.65f * dt;
    if (obstacle_x < -0.1f) {
        obstacle_x = 1.15f;
        runner_score += 10;
    }

    float player_h = (slide_timer > 0.0f && player_y <= 0.02f) ? 0.075f : 0.145f;
    if (obstacle_x < 0.245f && obstacle_x + 0.06f > 0.185f && player_y < 0.095f && player_h > 0.0f) {
        return 1; /* Collision */
    }
    return 0;
}
