package com.rumi.safety.application;

import com.rumi.safety.domain.model.ChecklistItemAnswer;
import com.rumi.safety.domain.model.ChecklistResponse;
import com.rumi.safety.domain.model.ChecklistTemplate;
import com.rumi.safety.domain.repository.ChecklistResponseRepository;
import com.rumi.safety.domain.repository.ChecklistTemplateRepository;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

/**
 * Use cases of post-earthquake checklists (US20).
 */
@Service
public class ChecklistApplicationService {

    public static final int MAX_RESPONSES = 200;
    private static final Instant END_OF_TIME = Instant.parse("9999-12-31T00:00:00Z");

    private final ChecklistTemplateRepository templateRepository;
    private final ChecklistResponseRepository responseRepository;
    private final Clock clock;

    public ChecklistApplicationService(
            ChecklistTemplateRepository templateRepository,
            ChecklistResponseRepository responseRepository,
            Clock clock
    ) {
        this.templateRepository = templateRepository;
        this.responseRepository = responseRepository;
        this.clock = clock;
    }

    /**
     * Returns the current template: the one with the highest version, with its items ordered by position.
     *
     * @throws ChecklistTemplateNotFoundException if no template exists
     */
    public ChecklistTemplate getCurrentTemplate() {
        return templateRepository.findCurrent().orElseThrow(ChecklistTemplateNotFoundException::noTemplate);
    }

    /**
     * Saves the checklist a resident submitted. The answers must cover every item of the template exactly once.
     *
     * @throws ChecklistTemplateNotFoundException if the template does not exist
     * @throws IllegalArgumentException           if the answers do not match the items of the template
     */
    public ChecklistResponse submitResponse(SubmitChecklistResponseCommand command) {
        ChecklistTemplate template = templateRepository.findById(command.templateId())
                .orElseThrow(() -> ChecklistTemplateNotFoundException.withId(command.templateId()));
        List<ChecklistItemAnswer> answers = command.answers().stream()
                .map(answer -> new ChecklistItemAnswer(UUID.randomUUID(), answer.itemId(), answer.checked()))
                .toList();
        Instant submittedAt = Instant.now(clock).truncatedTo(ChronoUnit.SECONDS);
        ChecklistResponse response = ChecklistResponse.submit(
                template, command.residentUserId(), command.buildingId(), answers, submittedAt);
        return responseRepository.save(response);
    }

    /**
     * The checklists the residents of a building submitted, newest first, for its administrator. {@code from} and
     * {@code to} are optional (inclusive start, exclusive end); {@code limit} goes from 1 to {@value #MAX_RESPONSES}.
     */
    public List<ChecklistResponse> listResponses(UUID buildingId, Instant from, Instant to, int limit) {
        if (limit < 1 || limit > MAX_RESPONSES) {
            throw new IllegalArgumentException("limit must be between 1 and " + MAX_RESPONSES);
        }
        Instant start = from == null ? Instant.EPOCH : from;
        Instant end = to == null ? END_OF_TIME : to;
        if (!start.isBefore(end)) {
            throw new IllegalArgumentException("from must be before to");
        }
        return responseRepository.findByBuilding(buildingId, start, end, limit);
    }
}
