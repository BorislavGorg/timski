package mk.znajko.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * Прикачена профилна слика, веќе исечена и намалена (квадрат, JPEG). Се чува во базата,
 * па останува и ако апликацијата се премести на друг сервер.
 */
@Entity
@Getter
@Setter
@NoArgsConstructor
public class AvatarImage {

    public static final int MAX_BYTES = 262_144;

    /** Случаен UUID: адресата на сликата не може да се погоди, а нова слика секогаш има нова адреса. */
    @Id
    @Column(length = 36)
    private String id;

    @Column(nullable = false, length = MAX_BYTES)
    private byte[] data;

    private Instant createdAt = Instant.now();

    public AvatarImage(String id, byte[] data) {
        this.id = id;
        this.data = data;
    }
}
