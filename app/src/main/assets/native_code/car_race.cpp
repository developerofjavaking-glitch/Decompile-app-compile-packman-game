#include <algorithm>
#include <cmath>
#include <vector>

// Simple C++17 3-Lane Highway Car Race Engine

struct TrafficCar {
    int lane;
    float y;
    bool passed;
};

class CarRaceEngine {
public:
    int targetLane = 1;
    float visualLaneX = 1.0f;
    int score = 0;
    bool crashed = false;
    std::vector<TrafficCar> traffic;

    void steerLeft() {
        if (!crashed && targetLane > 0) targetLane--;
    }

    void steerRight() {
        if (!crashed && targetLane < 2) targetLane++;
    }

    void step(float dt) {
        if (crashed) return;

        float speed = std::min(1.18f, 0.55f + score * 0.00035f);
        visualLaneX += (static_cast<float>(targetLane) - visualLaneX) * std::min(1.0f, dt * 14.0f);

        for (auto& car : traffic) {
            car.y += speed * dt;
            if (!car.passed && car.y > 0.88f) {
                car.passed = true;
                score += 20;
            }
            if (std::abs(static_cast<float>(car.lane) - visualLaneX) < 0.56f &&
                std::abs(car.y - 0.79f) < 0.115f) {
                crashed = true;
            }
        }

        traffic.erase(
            std::remove_if(traffic.begin(), traffic.end(), [](const TrafficCar& c) { return c.y >= 1.2f; }),
            traffic.end()
        );
    }
};
