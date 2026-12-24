package mk.znajko.web;

import mk.znajko.avatar.AvatarService;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;

/** Прикачените профилни слики. Јавни се: ги гледаат и играчите без сметка во игра во живо. */
@RestController
@RequestMapping("/api/avatars")
public class AvatarController {

    private final AvatarService avatarService;

    public AvatarController(AvatarService avatarService) {
        this.avatarService = avatarService;
    }

    @GetMapping("/{id}")
    public ResponseEntity<byte[]> image(@PathVariable String id) {
        byte[] image = avatarService.image(id);
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_JPEG)
                // новата слика секогаш има ново id, па оваа адреса никогаш не се менува
                .cacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePublic().immutable())
                .body(image);
    }
}
