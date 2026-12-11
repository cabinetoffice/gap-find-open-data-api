package gov.cabinetoffice.api.controllers;

import gov.cabinetoffice.api.dtos.submission.ApplicationListDTO;
import gov.cabinetoffice.api.dtos.submission.CountResponseDTO;
import gov.cabinetoffice.api.dtos.submission.SubmissionDetailDTO;
import gov.cabinetoffice.api.dtos.submission.SubmissionUpdateListDTO;
import gov.cabinetoffice.api.enums.SubmissionUpdateStatus;
import gov.cabinetoffice.api.models.ErrorMessage;
import gov.cabinetoffice.api.services.SubmissionsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/submissions")
@Tag(name = "Submissions", description = "API for handling applicants submissions")
@RequiredArgsConstructor
public class SubmissionsController {

	private final SubmissionsService submissionsService;

	@GetMapping("/updates")
	@Operation(summary = "List submission events after a cursor",
			description = "Returns the caller's submission events in event order. Store the returned cursor and send it as since on the next call.")
	@ApiResponses(value = {
			@ApiResponse(
					responseCode = "200", description = "Updates retrieved successfully. The list is empty when there is nothing new.",
					content = @Content(mediaType = "application/json",
							schema = @Schema(implementation = SubmissionUpdateListDTO.class)
					)
			),
			@ApiResponse(
					responseCode = "400", description = "since, status or limit is not valid",
					content = @Content(mediaType = "application/json",
							schema = @Schema(implementation = ErrorMessage.class)
					)
			),
			@ApiResponse(
					responseCode = "403", description = "Invalid API key provided",
					content = @Content(mediaType = "application/json",
							schema = @Schema(implementation = ErrorMessage.class)
					)
			)
	})
	public ResponseEntity<SubmissionUpdateListDTO> getSubmissionUpdates(final Principal principal,
			@Parameter(description = "Return only events after this cursor. Omit to start from the beginning.")
			@RequestParam(name = "since", required = false) final Long since,
			@Parameter(description = "Return only events with this status.")
			@RequestParam(name = "status", required = false) final SubmissionUpdateStatus status,
			@Parameter(description = "Maximum number of events to return, 1 to " + SubmissionsService.MAX_UPDATES_LIMIT + ". Defaults to 100.")
			@RequestParam(name = "limit", required = false) final Integer limit) {
		final int fundingOrganisationId = Integer.parseInt(principal.getName());
		log.info("funding organisation: " + fundingOrganisationId + ", updates since: " + since + ", status: " + status + ", limit: " + limit);

		final SubmissionUpdateListDTO response = this.submissionsService.getSubmissionUpdates(fundingOrganisationId, since, status, limit);

		return ResponseEntity.ok().body(response);
	}

	@GetMapping("/{ggisReferenceNumber}")
	@ApiResponses(value = {
			@ApiResponse(
					responseCode = "200", description = "Submissions retrieved successfully.",
					content = @Content(mediaType = "application/json",
							schema = @Schema(implementation = ApplicationListDTO.class)
					)
			),
			@ApiResponse(
					responseCode = "403", description = "Invalid API key provided",
					content = @Content(mediaType = "application/json",
							schema = @Schema(implementation = ErrorMessage.class)
					)
			),
			@ApiResponse(
					responseCode = "404", description = "No submissions found for funding organisation or GGIS ID",
					content = @Content(mediaType = "application/json",
							schema = @Schema(implementation = ErrorMessage.class)
					)
			)
	})
	public ResponseEntity<ApplicationListDTO> getSubmissionsByGgisRefNum(@PathVariable @NotNull final String ggisReferenceNumber, final Principal principal, @RequestParam(name = "page", required = false) Integer page) {
		final int fundingOrganisationId = Integer.parseInt(principal.getName());
		log.info("funding organisation: " + fundingOrganisationId + ", GGIS ID: " + ggisReferenceNumber);
		log.info("requested page: " + page);

        final ApplicationListDTO response;
        if (page == null || page < 1) {
            response = this.submissionsService.getSubmissionsByFundingOrgIdAndGgisReferenceNum(fundingOrganisationId, ggisReferenceNumber);
        } else {
            response = this.submissionsService.getSubmissionsByFundingOrgIdAndGgisReferenceNum(fundingOrganisationId, ggisReferenceNumber, page);
        }
		log.debug("results of submissionsService.getSubmissionsByFundingOrgIdAndGgisReferenceNum");
		log.debug(response.toString());

		return ResponseEntity.ok().body(response);
	}

	@GetMapping("/by-id/{submissionId}")
	@ApiResponses(value = {
			@ApiResponse(
					responseCode = "200", description = "Submission retrieved successfully.",
					content = @Content(mediaType = "application/json",
							schema = @Schema(implementation = SubmissionDetailDTO.class)
					)
			),
			@ApiResponse(
					responseCode = "400", description = "Submission id is not a valid UUID",
					content = @Content(mediaType = "application/json",
							schema = @Schema(implementation = ErrorMessage.class)
					)
			),
			@ApiResponse(
					responseCode = "403", description = "Invalid API key provided",
					content = @Content(mediaType = "application/json",
							schema = @Schema(implementation = ErrorMessage.class)
					)
			),
			@ApiResponse(
					responseCode = "404", description = "No submitted submission with this id for the funding organisation",
					content = @Content(mediaType = "application/json",
							schema = @Schema(implementation = ErrorMessage.class)
					)
			)
	})
	public ResponseEntity<SubmissionDetailDTO> getSubmissionById(@PathVariable @NotNull final UUID submissionId, final Principal principal) {
		final int fundingOrganisationId = Integer.parseInt(principal.getName());
		log.info("funding organisation: " + fundingOrganisationId + ", submission ID: " + submissionId);

		final SubmissionDetailDTO response = this.submissionsService.getSubmissionByIdAndFundingOrgId(submissionId, fundingOrganisationId);

		return ResponseEntity.ok().body(response);
	}

	public ResponseEntity<ApplicationListDTO> getSubmissionsByGgisRefNum(@PathVariable @NotNull final String ggisReferenceNumber, final Principal principal) {
		return getSubmissionsByGgisRefNum(ggisReferenceNumber, principal, null);
	}
}
