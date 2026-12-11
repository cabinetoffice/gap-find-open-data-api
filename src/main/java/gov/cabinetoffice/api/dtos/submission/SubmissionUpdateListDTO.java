package gov.cabinetoffice.api.dtos.submission;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SubmissionUpdateListDTO {

	/** The value to send back as since on the next call. */
	private long cursor;

	private boolean hasMore;

	private List<SubmissionUpdateDTO> updates;

}
