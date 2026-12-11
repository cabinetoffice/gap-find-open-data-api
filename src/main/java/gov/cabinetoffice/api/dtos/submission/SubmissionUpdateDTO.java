package gov.cabinetoffice.api.dtos.submission;

import gov.cabinetoffice.api.enums.SubmissionUpdateStatus;
import gov.cabinetoffice.api.enums.SubmissionUpdateType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.ZonedDateTime;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SubmissionUpdateDTO {

	private long eventId;

	private UUID submissionId;

	private String gapId;

	private String ggisReferenceNumber;

	private SubmissionUpdateType eventType;

	private SubmissionUpdateStatus status;

	private ZonedDateTime occurredAt;

}
