package gov.cabinetoffice.api.repositories;

import gov.cabinetoffice.api.dtos.submission.ApplicationDTO;
import gov.cabinetoffice.api.dtos.submission.ApplicationListDTO;
import gov.cabinetoffice.api.dtos.submission.SubmissionUpdateDTO;
import gov.cabinetoffice.api.enums.SubmissionUpdateType;
import gov.cabinetoffice.api.exceptions.SubmissionNotFoundException;
import gov.cabinetoffice.api.rowmappers.ApplicationDTORowMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.SqlParameterSource;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

@Slf4j
@RequiredArgsConstructor
@Repository
public class SubmissionJDBCRepository {

    public static final String APPLICATIONS_WITH_SUBMISSIONS_QUERY = """
            SELECT
               DISTINCT ga.grant_application_id AS applicationId,
               gs.ggis_identifier AS ggisReferenceNumber,
               ga.application_name AS applicationFormName,
               gs.scheme_contact AS contactEmail,
               gs.version AS applicationFormVersion
            FROM grant_submission s
            INNER JOIN grant_scheme gs
               ON gs.grant_scheme_id = s.scheme_id
            INNER JOIN grant_application ga
               ON ga.grant_application_id = s.application_id
            WHERE s.status = 'SUBMITTED'
            """;

    public static final String AND_FUNDING_ORG_CLAUSE = "AND gs.funder_id = :fundingOrgId \n";

    public static final String AND_GGIS_ID_CLAUSE = "AND gs.ggis_identifier = :ggisIdentifier \n";

    /*
     * event_log.funding_organisation_id is never populated, so funder scoping joins through the
     * submission. object_id is a varchar shared with advert and application ids, hence the
     * comparison against the submission id as text and the object_type filter.
     *
     * Event ids come from a sequence, and a row can commit after a higher id is already
     * visible. Events younger than a minute are held back so a cursor never moves past an
     * id that has not committed yet.
     */
    public static final String SUBMISSION_UPDATES_QUERY = """
            SELECT
               el.id AS event_id,
               el.event_type,
               el.time_stamp,
               s.id AS submission_id,
               s.gap_id,
               gs.ggis_identifier
            FROM grant_submission s
            INNER JOIN grant_scheme gs
               ON gs.grant_scheme_id = s.scheme_id
            INNER JOIN event_stream.event_log el
               ON el.object_id = s.id::text
            WHERE gs.funder_id = :fundingOrgId
               AND s.status = 'SUBMITTED'
               AND el.object_type = 'SUBMISSION'
               AND el.event_type IN (:eventTypes)
               AND el.id > :since
               AND el.created < now() - interval '1 minute'
            ORDER BY el.id
            LIMIT :limit
            """;

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public List<SubmissionUpdateDTO> getSubmissionUpdates(final int fundingOrgId, final long since,
            final List<SubmissionUpdateType> types, final int limit) {
        final SqlParameterSource parameters = new MapSqlParameterSource()
                .addValue("fundingOrgId", fundingOrgId)
                .addValue("eventTypes", types.stream().map(SubmissionUpdateType::getEventLogType).toList())
                .addValue("since", since)
                .addValue("limit", limit);

        return jdbcTemplate.query(SUBMISSION_UPDATES_QUERY, parameters, (rs, rowNum) -> {
            final String eventLogType = rs.getString("event_type");
            final SubmissionUpdateType type = SubmissionUpdateType.fromEventLogType(eventLogType)
                    .orElseThrow(() -> new IllegalStateException("Unexpected event type " + eventLogType));
            return SubmissionUpdateDTO.builder()
                    .eventId(rs.getLong("event_id"))
                    .submissionId(rs.getObject("submission_id", UUID.class))
                    .gapId(rs.getString("gap_id"))
                    .ggisReferenceNumber(rs.getString("ggis_identifier"))
                    .eventType(type)
                    .status(type.getStatus())
                    .occurredAt(rs.getObject("time_stamp", OffsetDateTime.class).atZoneSameInstant(ZoneOffset.UTC))
                    .build();
        });
    }

    @SuppressWarnings("StringBufferReplaceableByString")
    public ApplicationListDTO getApplicationSubmissionsByFundingOrganisationId(final int fundingOrgId) {
        // default to first page with page size 100 when no page provided
        return getApplicationSubmissionsByFundingOrganisationId(fundingOrgId, 1);
    }

    @SuppressWarnings("StringBufferReplaceableByString")
    public ApplicationListDTO getApplicationSubmissionsByFundingOrganisationId(final int fundingOrgId, final int page) {
        final int pageSize = 100;
        final int safePage = page < 1 ? 1 : page;
        final int offset = (safePage - 1) * pageSize;

        final SqlParameterSource applicationParameters = new MapSqlParameterSource()
                .addValue("fundingOrgId", fundingOrgId)
                .addValue("limit", pageSize)
                .addValue("offset", offset);

        final String query = new StringBuilder(APPLICATIONS_WITH_SUBMISSIONS_QUERY)
                .append(AND_FUNDING_ORG_CLAUSE)
                .append("LIMIT :limit \n")
                .append("OFFSET :offset \n")
                .toString();

        log.info(query);

        final List<ApplicationDTO> applications = jdbcTemplate.query(query, applicationParameters, new ApplicationDTORowMapper());

        if (applications.isEmpty()) {
            final String msg = "No applications found for this funding organisation";
            log.info(msg);
            throw new SubmissionNotFoundException(msg);
        }

        return ApplicationListDTO.builder()
                .applications(applications)
                .build();
    }

    @SuppressWarnings("StringBufferReplaceableByString")
    public ApplicationListDTO getApplicationSubmissionsByFundingOrganisationIdAndGgisIdentifier(final int fundingOrgId, final String ggisIdentifier) {
        // default to first page with page size 100 when no page provided
        return getApplicationSubmissionsByFundingOrganisationIdAndGgisIdentifier(fundingOrgId, ggisIdentifier, 1);
    }

    @SuppressWarnings("StringBufferReplaceableByString")
    public ApplicationListDTO getApplicationSubmissionsByFundingOrganisationIdAndGgisIdentifier(final int fundingOrgId, final String ggisIdentifier, final int page) {
        final int pageSize = 100;
        final int safePage = page < 1 ? 1 : page;
        final int offset = (safePage - 1) * pageSize;

        final SqlParameterSource applicationParameters = new MapSqlParameterSource()
                .addValue("fundingOrgId", fundingOrgId)
                .addValue("ggisIdentifier", ggisIdentifier)
                .addValue("limit", pageSize)
                .addValue("offset", offset);

        final String query = new StringBuilder(APPLICATIONS_WITH_SUBMISSIONS_QUERY)
                .append(AND_FUNDING_ORG_CLAUSE)
                .append(AND_GGIS_ID_CLAUSE)
                .append("LIMIT :limit \n")
                .append("OFFSET :offset \n")
                .toString();

        log.info(query);

        final List<ApplicationDTO> applications = jdbcTemplate.query(query, applicationParameters, new ApplicationDTORowMapper());

        if (applications.isEmpty()) {
            final String msg = "No applications found for this funding organisation with GGIS identifier " + ggisIdentifier;
            log.info(msg);
            throw new SubmissionNotFoundException(msg);
        }

        return ApplicationListDTO.builder()
                .applications(applications)
                .build();
    }

    public int countApplicationsByFundingOrganisationId(final int fundingOrgId) {
        final String countQuery = """
            SELECT COUNT(DISTINCT ga.grant_application_id) AS total
            FROM grant_submission s
            INNER JOIN grant_scheme gs ON gs.grant_scheme_id = s.scheme_id
            INNER JOIN grant_application ga ON ga.grant_application_id = s.application_id
            WHERE s.status = 'SUBMITTED' AND gs.funder_id = :fundingOrgId
        """;
        final SqlParameterSource params = new MapSqlParameterSource().addValue("fundingOrgId", fundingOrgId);
        Integer result = jdbcTemplate.queryForObject(countQuery, params, Integer.class);
        return result == null ? 0 : result;
    }

    public int countApplicationsByFundingOrganisationIdAndGgisIdentifier(final int fundingOrgId, final String ggisIdentifier) {
        final String countQuery = """
            SELECT COUNT(DISTINCT ga.grant_application_id) AS total
            FROM grant_submission s
            INNER JOIN grant_scheme gs ON gs.grant_scheme_id = s.scheme_id
            INNER JOIN grant_application ga ON ga.grant_application_id = s.application_id
            WHERE s.status = 'SUBMITTED' AND gs.funder_id = :fundingOrgId AND gs.ggis_identifier = :ggisIdentifier
        """;
        final SqlParameterSource params = new MapSqlParameterSource()
                .addValue("fundingOrgId", fundingOrgId)
                .addValue("ggisIdentifier", ggisIdentifier);
        Integer result = jdbcTemplate.queryForObject(countQuery, params, Integer.class);
        return result == null ? 0 : result;
    }
}
