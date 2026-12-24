package mk.znajko.avatar;

import mk.znajko.model.AvatarImage;
import mk.znajko.repository.AvatarImageRepository;
import mk.znajko.repository.PlayerRepository;
import mk.znajko.web.ApiException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Аватари на корисниците и играчите. Во базата се чува само кратка ознака:
 * клуч на готов аватар ("fox", сликата е static/img/avatars/fox.svg) или "upload:{id}"
 * за прикачена слика (табела avatar_image, адреса /api/avatars/{id}).
 */
@Service
public class AvatarService {

    /** Истата листа, по ист редослед, е во static/js/avatar.js. */
    public static final List<String> PRESETS = List.of("owl", "fox", "cat", "panda", "lion", "frog", "penguin",
            "bunny", "robot", "astronaut", "wizard", "luna", "max", "zara", "leo");
    /** Го добива секој што не избрал аватар. */
    public static final String DEFAULT = "owl";

    private static final String UPLOAD = "upload:";

    private final AvatarImageRepository imageRepository;
    private final PlayerRepository playerRepository;

    public AvatarService(AvatarImageRepository imageRepository, PlayerRepository playerRepository) {
        this.imageRepository = imageRepository;
        this.playerRepository = playerRepository;
    }

    /** Проверен избор. Ако има слика, таа уште не е запишана во базата (види {@link #save}). */
    public record Choice(String ref, byte[] image) {
    }

    public static String orDefault(String avatar) {
        return avatar == null || avatar.isBlank() ? DEFAULT : avatar;
    }

    /**
     * Го проверува изборот и ја обработува сликата, без да пишува во базата.
     *
     * @param avatar    ознака на аватар (готов, или веќе зачуваната слика на корисникот), може да е null
     * @param imageData нова слика како data URL, може да е null
     * @param current   сегашниот аватар на корисникот, или null за нов корисник и за гостин
     */
    public Choice prepare(String avatar, String imageData, String current) {
        if (imageData != null && !imageData.isBlank()) {
            return new Choice(null, ImageProcessor.process(imageData));
        }
        if (avatar == null || avatar.isBlank()) {
            return new Choice(orDefault(current), null);
        }
        // туѓа прикачена слика не може да се користи: дозволена е само сопствената
        if (PRESETS.contains(avatar) || avatar.equals(current)) {
            return new Choice(avatar, null);
        }
        throw ApiException.badRequest("error.avatar.unknown");
    }

    /** Ја запишува сликата (ако има) и ја враќа ознаката што се чува кај корисникот или играчот. */
    @Transactional
    public String save(Choice choice) {
        if (choice.image() == null) {
            return choice.ref();
        }
        AvatarImage image = imageRepository.save(new AvatarImage(UUID.randomUUID().toString(), choice.image()));
        return UPLOAD + image.getId();
    }

    /** Старата слика се брише, освен ако ја користи играч од некоја игра во живо. */
    @Transactional
    public void deleteIfUnused(String avatar) {
        if (avatar != null && avatar.startsWith(UPLOAD) && !playerRepository.existsByAvatar(avatar)) {
            imageRepository.deleteById(avatar.substring(UPLOAD.length()));
        }
    }

    @Transactional(readOnly = true)
    public byte[] image(String id) {
        return imageRepository.findById(id).map(AvatarImage::getData)
                .orElseThrow(() -> ApiException.notFound("error.avatar.notFound"));
    }
}
