package mk.znajko.web;

import mk.znajko.security.AuthUser;
import mk.znajko.service.TopicService;
import mk.znajko.web.dto.TopicDtos.TopicDto;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/topics")
public class TopicController {

    private final TopicService topicService;

    public TopicController(TopicService topicService) {
        this.topicService = topicService;
    }

    /** user е null ако барањето е без најава. */
    @GetMapping
    public List<TopicDto> list(@AuthenticationPrincipal AuthUser user) {
        return topicService.listTopics(user);
    }
}
