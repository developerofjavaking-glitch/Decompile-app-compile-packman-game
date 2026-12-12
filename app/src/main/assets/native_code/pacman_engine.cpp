#include <array>
#include <cmath>

// Simple C++17 Pac-Man Grid Engine

enum class Dir { None, Up, Down, Left, Right };

struct Ghost {
    float x;
    float y;
    Dir dir;
    bool frightened;
};

class PacManEngine {
public:
    static constexpr int COLS = 28;
    static constexpr int ROWS = 31;

    float pacX = 14.0f;
    float pacY = 23.0f;
    Dir pacDir = Dir::Left;
    int score = 0;
    int lives = 3;

    std::array<Ghost, 4> ghosts{{
        {13.5f, 11.0f, Dir::Left, false},
        {13.5f, 14.0f, Dir::Up, false},
        {11.5f, 14.0f, Dir::Right, false},
        {15.5f, 14.0f, Dir::Left, false}
    }};

    void step(float dt) {
        constexpr float speed = 7.4f;
        switch (pacDir) {
            case Dir::Left:  pacX -= speed * dt; break;
            case Dir::Right: pacX += speed * dt; break;
            case Dir::Up:    pacY -= speed * dt; break;
            case Dir::Down:  pacY += speed * dt; break;
            case Dir::None:  break;
        }

        // Wrap horizontal tunnel
        if (pacX < 0.0f) pacX += static_cast<float>(COLS);
        if (pacX >= static_cast<float>(COLS)) pacX -= static_cast<float>(COLS);

        // Simple ghost distance check
        for (auto& g : ghosts) {
            float dx = pacX - g.x;
            float dy = pacY - g.y;
            if (std::hypot(dx, dy) < 0.72f) {
                if (g.frightened) {
                    score += 200;
                    g.x = 13.5f;
                    g.y = 14.0f;
                    g.frightened = false;
                } else if (lives > 0) {
                    lives--;
                    pacX = 14.0f;
                    pacY = 23.0f;
                }
            }
        }
    }
};
