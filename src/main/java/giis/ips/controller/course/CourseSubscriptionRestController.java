package giis.ips.controller.course;

import giis.ips.controller.MessageResponse;
import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.exception.ForbiddenException;
import giis.ips.domain.model.course.SubscriptionStatus;
import giis.ips.domain.model.user.Role;
import giis.ips.security.ProfileSession;
import giis.ips.security.RequiresRole;
import giis.ips.service.course.CourseService;
import org.springframework.context.MessageSource;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Locale;

/**
 * Inscripción del cliente actual en un curso: {@code POST} la crea (con plaza o en lista de espera) y
 * {@code DELETE} la da de baja.
 */
@RestController
@RequestMapping("/api/courses/{courseId}/subscriptions")
@RequiresRole(Role.CLIENT)
public class CourseSubscriptionRestController {

    private final CourseService courseService;
    private final ProfileSession profileSession;
    private final MessageSource messageSource;

    public CourseSubscriptionRestController(CourseService courseService, ProfileSession profileSession,
                                            MessageSource messageSource) {
        this.courseService = courseService;
        this.profileSession = profileSession;
        this.messageSource = messageSource;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SubscriptionResponse enroll(@PathVariable long courseId, Locale locale) throws ApplicationException {
        SubscriptionStatus status = courseService.enroll(courseId, currentClientId());
        return new SubscriptionResponse(status,
                messageSource.getMessage("course.enrolled." + status, null, locale));
    }

    @DeleteMapping("/mine")
    public MessageResponse unsubscribe(@PathVariable long courseId, Locale locale) throws ApplicationException {
        courseService.unsubscribe(courseId, currentClientId());
        return new MessageResponse(messageSource.getMessage("course.unsubscribed", null, locale));
    }

    private long currentClientId() throws ForbiddenException {
        return profileSession.getCurrentUser()
                .orElseThrow(() -> new ForbiddenException("forbidden"))
                .id();
    }
}
