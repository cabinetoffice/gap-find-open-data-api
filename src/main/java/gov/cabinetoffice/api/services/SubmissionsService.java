package gov.cabinetoffice.api.services;

import gov.cabinetoffice.api.dtos.submission.ApplicationListDTO;
import gov.cabinetoffice.api.dtos.submission.ApplicationSummaryDTO;
import gov.cabinetoffice.api.dtos.submission.ApplicationSummaryListDTO;
import gov.cabinetoffice.api.dtos.submission.CountResponseDTO;
import gov.cabinetoffice.api.dtos.submission.SubmissionDTO;
import gov.cabinetoffice.api.dtos.submission.SubmissionDetailDTO;
import gov.cabinetoffice.api.dtos.submission.SubmissionUpdateDTO;
import gov.cabinetoffice.api.dtos.submission.SubmissionUpdateListDTO;
import gov.cabinetoffice.api.entities.Submission;
import gov.cabinetoffice.api.enums.SubmissionStatus;
import gov.cabinetoffice.api.enums.SubmissionUpdateStatus;
import gov.cabinetoffice.api.enums.SubmissionUpdateType;
import gov.cabinetoffice.api.exceptions.InvalidQueryParameterException;
import gov.cabinetoffice.api.exceptions.SubmissionNotFoundException;
import gov.cabinetoffice.api.mappers.SubmissionMapper;
import gov.cabinetoffice.api.repositories.SubmissionJDBCRepository;
import gov.cabinetoffice.api.repositories.SubmissionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SubmissionsService {

	private static final int PAGE_SIZE = 100;

	public static final int MAX_UPDATES_LIMIT = 500;

	private final SubmissionRepository submissionRepository;
	private final SubmissionJDBCRepository submissionJdbcRepository;
	private final SubmissionMapper submissionMapper;

	public ApplicationListDTO getSubmissionsByFundingOrgId(int fundingOrgId) {
		// default to first page of submissions when no page provided
		return getSubmissionsByFundingOrgId(fundingOrgId, 1);
	}

	public ApplicationListDTO getSubmissionsByFundingOrgId(int fundingOrgId, int page) {
		// fetch all applications (no application-level pagination)
		final ApplicationListDTO applicationDTO = submissionJdbcRepository.getApplicationSubmissionsByFundingOrganisationId(fundingOrgId);

		final int safePage = page < 1 ? 1 : page;
		final Pageable pageable = PageRequest.of(safePage - 1, PAGE_SIZE);

		applicationDTO.getApplications().forEach(a -> {
			final int total = submissionRepository.countByStatusAndApplicationGrantApplicationId(SubmissionStatus.SUBMITTED, a.getApplicationId());
			a.setTotalSubmissions(total);
			final int pages = (int) Math.ceil((double) total / PAGE_SIZE);
			a.setTotalSubmissionPages(pages);

			final List<Submission> submissions = submissionRepository.findByStatusAndApplicationGrantApplicationId(SubmissionStatus.SUBMITTED, a.getApplicationId(), pageable);
			a.setSubmissions(
					submissions.stream()
						.map(submissionMapper::submissionToSubmissionDto)
						.toList()
			);
		});

		return applicationDTO;
	}

	public ApplicationListDTO getSubmissionsByFundingOrgIdAndGgisReferenceNum(int fundingOrgId, String ggisReferenceNumber) {
		// default to first page when no page provided
		return getSubmissionsByFundingOrgIdAndGgisReferenceNum(fundingOrgId, ggisReferenceNumber, 1);
	}

	public ApplicationListDTO getSubmissionsByFundingOrgIdAndGgisReferenceNum(int fundingOrgId, String ggisReferenceNumber, int page) {
		// fetch all applications matching GGIS (no application-level pagination)
		final ApplicationListDTO applicationDTO = submissionJdbcRepository.getApplicationSubmissionsByFundingOrganisationIdAndGgisIdentifier(fundingOrgId, ggisReferenceNumber);

		final int safePage = page < 1 ? 1 : page;
		final Pageable pageable = PageRequest.of(safePage - 1, PAGE_SIZE);

		applicationDTO.getApplications().forEach(a -> {
			final int total = submissionRepository.countByStatusAndApplicationGrantApplicationId(SubmissionStatus.SUBMITTED, a.getApplicationId());
			a.setTotalSubmissions(total);
			final int pages = (int) Math.ceil((double) total / PAGE_SIZE);
			a.setTotalSubmissionPages(pages);
			final List<Submission> submissions = submissionRepository.findByStatusAndApplicationGrantApplicationId(SubmissionStatus.SUBMITTED, a.getApplicationId(), pageable);
			a.setSubmissions(
					submissions.stream()
						.map(submissionMapper::submissionToSubmissionDto)
						.toList()
			);
		});

 	return applicationDTO;
 }

 public ApplicationSummaryListDTO getApplicationSummariesByFundingOrgIdAndGgisReferenceNum(int fundingOrgId, String ggisReferenceNumber) {
 	return getApplicationSummariesByFundingOrgIdAndGgisReferenceNum(fundingOrgId, ggisReferenceNumber, 1);
 }

 public ApplicationSummaryListDTO getApplicationSummariesByFundingOrgIdAndGgisReferenceNum(int fundingOrgId, String ggisReferenceNumber, int page) {
 	final ApplicationListDTO applications = submissionJdbcRepository.getApplicationSubmissionsByFundingOrganisationIdAndGgisIdentifier(fundingOrgId, ggisReferenceNumber, page);

 	final List<ApplicationSummaryDTO> summaries = applications.getApplications().stream().map(a -> {
 		final int total = submissionRepository.countByStatusAndApplicationGrantApplicationId(SubmissionStatus.SUBMITTED, a.getApplicationId());
 		final int pages = (int) Math.ceil((double) total / PAGE_SIZE);
 		return ApplicationSummaryDTO.builder()
 				.applicationFormName(a.getApplicationFormName())
 				.grantAdminEmailAddress(a.getGrantAdminEmailAddress())
 				.ggisReferenceNumber(a.getGgisReferenceNumber())
 				.applicationFormVersion(a.getApplicationFormVersion())
 				.totalSubmissions(total)
 				.totalSubmissionPages(pages)
 				.build();
 	}).toList();

 	int totalApplications = submissionJdbcRepository.countApplicationsByFundingOrganisationIdAndGgisIdentifier(fundingOrgId, ggisReferenceNumber);
 	int totalApplicationPages = (int) Math.ceil((double) totalApplications / PAGE_SIZE);

 	return ApplicationSummaryListDTO.builder()
 			.totalApplications(totalApplications)
 			.totalApplicationPages(totalApplicationPages)
 			.applications(summaries)
 			.build();
 }

 public ApplicationSummaryListDTO getApplicationSummariesByFundingOrgId(int fundingOrgId) {
 	return getApplicationSummariesByFundingOrgId(fundingOrgId, 1);
 }

	public ApplicationSummaryListDTO getApplicationSummariesByFundingOrgId(int fundingOrgId, int page) {
		final ApplicationListDTO applications = submissionJdbcRepository.getApplicationSubmissionsByFundingOrganisationId(fundingOrgId, page);

		final List<ApplicationSummaryDTO> summaries = applications.getApplications().stream().map(a -> {
			final int total = submissionRepository.countByStatusAndApplicationGrantApplicationId(SubmissionStatus.SUBMITTED, a.getApplicationId());
			final int pages = (int) Math.ceil((double) total / PAGE_SIZE);
			return ApplicationSummaryDTO.builder()
					.applicationFormName(a.getApplicationFormName())
					.grantAdminEmailAddress(a.getGrantAdminEmailAddress())
					.ggisReferenceNumber(a.getGgisReferenceNumber())
					.applicationFormVersion(a.getApplicationFormVersion())
					.totalSubmissions(total)
					.totalSubmissionPages(pages)
					.build();
		}).toList();

		int totalApplications = submissionJdbcRepository.countApplicationsByFundingOrganisationId(fundingOrgId);
		int totalApplicationPages = (int) Math.ceil((double) totalApplications / PAGE_SIZE);

		return ApplicationSummaryListDTO.builder()
				.totalApplications(totalApplications)
				.totalApplicationPages(totalApplicationPages)
				.applications(summaries)
				.build();
	}

	public SubmissionDetailDTO getSubmissionByIdAndFundingOrgId(UUID submissionId, int fundingOrgId) {
		// a submission owned by another funder is reported as not found, so ids cannot be probed
		final Submission submission = submissionRepository
			.findByIdAndStatusAndSchemeFunderId(submissionId, SubmissionStatus.SUBMITTED, fundingOrgId)
			.orElseThrow(() -> new SubmissionNotFoundException("No submission found with id " + submissionId));

		final SubmissionDTO submissionDTO = submissionMapper.submissionToSubmissionDto(submission);

		return SubmissionDetailDTO.builder()
				.submissionId(submissionDTO.getSubmissionId())
				.gapId(submissionDTO.getGapId())
				.ggisReferenceNumber(submission.getScheme().getGgisIdentifier())
				.applicationFormName(submission.getApplication().getApplicationName())
				.grantApplicantEmailAddress(submissionDTO.getGrantApplicantEmailAddress())
				.submittedTimeStamp(submissionDTO.getSubmittedTimeStamp())
				.sections(submissionDTO.getSections())
				.build();
	}

	public SubmissionUpdateListDTO getSubmissionUpdates(int fundingOrgId, Long since, SubmissionUpdateStatus status, Integer limit) {
		final long from = since == null ? 0 : since;
		if (from < 0) {
			throw new InvalidQueryParameterException("since must be zero or more");
		}
		final int pageSize = limit == null ? PAGE_SIZE : limit;
		if (pageSize < 1 || pageSize > MAX_UPDATES_LIMIT) {
			throw new InvalidQueryParameterException("limit must be between 1 and " + MAX_UPDATES_LIMIT);
		}

		// one extra row tells us whether another page exists, so an exactly full last page reports no more
		final List<SubmissionUpdateDTO> rows = submissionJdbcRepository.getSubmissionUpdates(fundingOrgId, from,
				SubmissionUpdateType.withStatus(status), pageSize + 1);
		final boolean hasMore = rows.size() > pageSize;
		final List<SubmissionUpdateDTO> updates = hasMore ? rows.subList(0, pageSize) : rows;
		final long cursor = updates.isEmpty() ? from : updates.get(updates.size() - 1).getEventId();

		return SubmissionUpdateListDTO.builder()
				.cursor(cursor)
				.hasMore(hasMore)
				.updates(updates)
				.build();
	}

	public CountResponseDTO getSubmissionsCountByFundingOrgId(int fundingOrgId) {
		int total = submissionJdbcRepository.countApplicationsByFundingOrganisationId(fundingOrgId);
		int totalPages = (int) Math.ceil((double) total / PAGE_SIZE);
		return CountResponseDTO.builder().totalCount(total).totalPages(totalPages).build();
	}

	public CountResponseDTO getSubmissionsCountByFundingOrgIdAndGgisReferenceNum(int fundingOrgId, String ggisReferenceNumber) {
		int total = submissionJdbcRepository.countApplicationsByFundingOrganisationIdAndGgisIdentifier(fundingOrgId, ggisReferenceNumber);
		int totalPages = (int) Math.ceil((double) total / PAGE_SIZE);
		return CountResponseDTO.builder().totalCount(total).totalPages(totalPages).build();
	}
}
