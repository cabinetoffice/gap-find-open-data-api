package gov.cabinetoffice.api.repositories;

import gov.cabinetoffice.api.dtos.submission.ApplicationDTO;
import gov.cabinetoffice.api.dtos.submission.ApplicationListDTO;
import gov.cabinetoffice.api.dtos.submission.SubmissionUpdateDTO;
import gov.cabinetoffice.api.enums.SubmissionUpdateStatus;
import gov.cabinetoffice.api.enums.SubmissionUpdateType;
import gov.cabinetoffice.api.exceptions.SubmissionNotFoundException;
import gov.cabinetoffice.api.rowmappers.ApplicationDTORowMapper;
import org.mockito.ArgumentCaptor;
import org.springframework.jdbc.core.RowMapper;

import java.sql.ResultSet;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EmptySource;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;

import org.mockito.InjectMocks;
import org.mockito.Mock;

import static org.mockito.Mockito.when;

import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.SqlParameterSource;

import java.util.List;

@ExtendWith(MockitoExtension.class)
class SubmissionJDBCRepositoryTest {

    @Mock
    private NamedParameterJdbcTemplate jdbcTemplate;

    @InjectMocks
    private SubmissionJDBCRepository repositoryUnderTest;

    public static final int FUNDING_ORG_ID = 965;
    public static final String GGIS_IDENTIFIER = "SCH-2023-08-07";

    @Test
    void getApplicationSubmissionsByFundingOrganisationId_ReturnsExpectedSubmissions() {
        final ApplicationDTO applicationDTO = ApplicationDTO.builder()
                .applicationId(159836)
                .grantAdminEmailAddress("gavin.cook@and.digital")
                .ggisReferenceNumber("SCH-2023-08-07")
                .applicationFormName("Woodland services grant")
                .build();

        final List<ApplicationDTO> applicationDTOList = List.of(applicationDTO);

        final String query = SubmissionJDBCRepository.APPLICATIONS_WITH_SUBMISSIONS_QUERY +
                SubmissionJDBCRepository.AND_FUNDING_ORG_CLAUSE;

        when(jdbcTemplate.query(eq(query), any(SqlParameterSource.class), any(ApplicationDTORowMapper.class)))
                .thenReturn(applicationDTOList);

        final ApplicationListDTO methodResponse = repositoryUnderTest.getApplicationSubmissionsByFundingOrganisationId(FUNDING_ORG_ID);

        assertThat(methodResponse.getApplications()).containsOnly(applicationDTO);
    }

    @ParameterizedTest
    @EmptySource
    void getApplicationSubmissionsByFundingOrganisationId_ThrowsSubmissionNotFoundException(List<ApplicationDTO> submissions) {

        final String query = SubmissionJDBCRepository.APPLICATIONS_WITH_SUBMISSIONS_QUERY +
                SubmissionJDBCRepository.AND_FUNDING_ORG_CLAUSE;

        when(jdbcTemplate.query(eq(query), any(SqlParameterSource.class), any(ApplicationDTORowMapper.class)))
                .thenReturn(submissions);

        assertThatExceptionOfType(SubmissionNotFoundException.class)
                .isThrownBy(() -> repositoryUnderTest.getApplicationSubmissionsByFundingOrganisationId(FUNDING_ORG_ID));
    }

    @Test
    void getApplicationSubmissionsByFundingOrganisationIdAndGgisIdentifier_ReturnsExpectedSubmissions() {
        final ApplicationDTO applicationDTO = ApplicationDTO.builder()
                .applicationId(159836)
                .grantAdminEmailAddress("gavin.cook@and.digital")
                .ggisReferenceNumber("SCH-2023-08-07")
                .applicationFormName("Woodland services grant")
                .build();

        final List<ApplicationDTO> applicationDTOList = List.of(applicationDTO);

        final String query = SubmissionJDBCRepository.APPLICATIONS_WITH_SUBMISSIONS_QUERY +
                SubmissionJDBCRepository.AND_FUNDING_ORG_CLAUSE +
                SubmissionJDBCRepository.AND_GGIS_ID_CLAUSE;

        when(jdbcTemplate.query(eq(query), any(SqlParameterSource.class), any(ApplicationDTORowMapper.class)))
                .thenReturn(applicationDTOList);

        final ApplicationListDTO methodResponse = repositoryUnderTest.getApplicationSubmissionsByFundingOrganisationIdAndGgisIdentifier(FUNDING_ORG_ID, GGIS_IDENTIFIER);

        assertThat(methodResponse.getApplications()).containsOnly(applicationDTO);
    }

    @ParameterizedTest
    @EmptySource
    void getApplicationSubmissionsByFundingOrganisationIdAndGgisIdentifier_ThrowsSubmissionNotFoundException(List<ApplicationDTO> submissions) {

        final String query = SubmissionJDBCRepository.APPLICATIONS_WITH_SUBMISSIONS_QUERY +
                SubmissionJDBCRepository.AND_FUNDING_ORG_CLAUSE +
                SubmissionJDBCRepository.AND_GGIS_ID_CLAUSE;

        when(jdbcTemplate.query(eq(query), any(SqlParameterSource.class), any(ApplicationDTORowMapper.class)))
                .thenReturn(submissions);

        assertThatExceptionOfType(SubmissionNotFoundException.class)
                .isThrownBy(() -> repositoryUnderTest.getApplicationSubmissionsByFundingOrganisationIdAndGgisIdentifier(FUNDING_ORG_ID, GGIS_IDENTIFIER));
    }

    @Test
    @SuppressWarnings("unchecked")
    void getSubmissionUpdates_ScopesToFunderAndMapsRows() throws Exception {
        final ArgumentCaptor<SqlParameterSource> params = ArgumentCaptor.forClass(SqlParameterSource.class);
        final ArgumentCaptor<RowMapper<SubmissionUpdateDTO>> rowMapper = ArgumentCaptor.forClass(RowMapper.class);
        when(jdbcTemplate.query(eq(SubmissionJDBCRepository.SUBMISSION_UPDATES_QUERY), params.capture(), rowMapper.capture()))
                .thenReturn(List.of());

        repositoryUnderTest.getSubmissionUpdates(FUNDING_ORG_ID, 48190L, List.of(SubmissionUpdateType.SUBMITTED), 101);

        assertThat(params.getValue().getValue("fundingOrgId")).isEqualTo(FUNDING_ORG_ID);
        assertThat(params.getValue().getValue("since")).isEqualTo(48190L);
        assertThat(params.getValue().getValue("limit")).isEqualTo(101);
        assertThat((List<String>) params.getValue().getValue("eventTypes")).containsExactly("SUBMISSION_PUBLISHED");

        final UUID submissionId = UUID.randomUUID();
        final ResultSet rs = org.mockito.Mockito.mock(ResultSet.class);
        when(rs.getLong("event_id")).thenReturn(48201L);
        when(rs.getString("event_type")).thenReturn("SUBMISSION_PUBLISHED");
        when(rs.getObject("submission_id", UUID.class)).thenReturn(submissionId);
        when(rs.getString("gap_id")).thenReturn("GAP-PRD-202608291341-286601-119027");
        when(rs.getString("ggis_identifier")).thenReturn("GGIS-2026-0041");
        when(rs.getObject("time_stamp", OffsetDateTime.class))
                .thenReturn(OffsetDateTime.of(2026, 10, 19, 15, 32, 4, 0, ZoneOffset.ofHours(1)));

        final SubmissionUpdateDTO row = rowMapper.getValue().mapRow(rs, 0);

        assertThat(row.getEventId()).isEqualTo(48201L);
        assertThat(row.getSubmissionId()).isEqualTo(submissionId);
        assertThat(row.getGapId()).isEqualTo("GAP-PRD-202608291341-286601-119027");
        assertThat(row.getGgisReferenceNumber()).isEqualTo("GGIS-2026-0041");
        assertThat(row.getEventType()).isEqualTo(SubmissionUpdateType.SUBMITTED);
        assertThat(row.getStatus()).isEqualTo(SubmissionUpdateStatus.SUBMITTED);
        assertThat(row.getOccurredAt()).hasToString("2026-10-19T14:32:04Z");
    }
}