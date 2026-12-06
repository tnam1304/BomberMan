package bomberman.enums;

public enum EnemyType {
    WANDER,      // Ký tự 'E': Quái thường đi ngẫu nhiên
    CHASING,     // Ký tự 'C': Quái AI tìm đường ngắn nhất BFS
    GHOST,       // Ký tự 'G': Quái bóng ma đi xuyên gạch
    FLAME_TRAP   // Ký tự 'F': Bẫy lửa cố định trên bản đồ
}