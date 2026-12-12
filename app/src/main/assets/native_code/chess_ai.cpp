#include <array>
#include <cmath>

// Simple C++17 Chess Board & Material Evaluator

enum class PieceType { Empty = 0, Pawn = 100, Knight = 320, Bishop = 330, Rook = 500, Queen = 900, King = 20000 };

struct ChessSquare {
    int color; // 1 = White, -1 = Black, 0 = Empty
    PieceType type;
};

class ChessBoard {
public:
    std::array<std::array<ChessSquare, 8>, 8> grid{};

    ChessBoard() {
        reset();
    }

    void reset() {
        const PieceType back[8] = {
            PieceType::Rook, PieceType::Knight, PieceType::Bishop, PieceType::Queen,
            PieceType::King, PieceType::Bishop, PieceType::Knight, PieceType::Rook
        };
        for (int r = 0; r < 8; ++r) {
            for (int c = 0; c < 8; ++c) {
                if (r == 0) grid[r][c] = {-1, back[c]};
                else if (r == 1) grid[r][c] = {-1, PieceType::Pawn};
                else if (r == 6) grid[r][c] = {1, PieceType::Pawn};
                else if (r == 7) grid[r][c] = {1, back[c]};
                else grid[r][c] = {0, PieceType::Empty};
            }
        }
    }

    int evaluateMaterial() const {
        int score = 0;
        for (int r = 0; r < 8; ++r) {
            for (int c = 0; c < 8; ++c) {
                const auto& sq = grid[r][c];
                if (sq.color != 0) {
                    int centerBonus = static_cast<int>((7.0 - std::abs(r - 3.5) - std::abs(c - 3.5)) * 5.0);
                    score += sq.color * (static_cast<int>(sq.type) + centerBonus);
                }
            }
        }
        return score;
    }
};
