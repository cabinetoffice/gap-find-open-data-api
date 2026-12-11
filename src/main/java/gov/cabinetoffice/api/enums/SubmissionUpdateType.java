package gov.cabinetoffice.api.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * The submission events exposed to funders, and the event_stream.event_log event type
 * each one is read from. Created and updated events are deliberately absent: they are
 * raised while a submission is still in progress, which this API never exposes.
 */
@Getter
@RequiredArgsConstructor
public enum SubmissionUpdateType {

	SUBMITTED("SUBMISSION_PUBLISHED", SubmissionUpdateStatus.SUBMITTED);

	private final String eventLogType;

	private final SubmissionUpdateStatus status;

	public static List<SubmissionUpdateType> withStatus(SubmissionUpdateStatus status) {
		return Arrays.stream(values()).filter(type -> status == null || type.status == status).toList();
	}

	public static Optional<SubmissionUpdateType> fromEventLogType(String eventLogType) {
		return Arrays.stream(values()).filter(type -> type.eventLogType.equals(eventLogType)).findFirst();
	}

}
