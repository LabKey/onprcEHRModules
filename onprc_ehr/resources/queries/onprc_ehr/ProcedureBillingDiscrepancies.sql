PARAMETERS(StartDate TIMESTAMP, EndDate TIMESTAMP)

WITH AllProcedures AS (
    -- Part 1: charges already in billing
    SELECT
        pfr.id,
        pfr.date,
        pfr.project.displayName         AS ProjectBilledTo,
        pfr.assignmentAtTime,
        pfr.chargeType,
        COALESCE(pfr.procedureId.name, pfr.item) AS ProcedureName,
        pfr.procedureId,
        pfr.chargeId,
        pfr.unitCost,
        pfr.matchesProject,
        pfr.taskId,
        'In billing'                    AS FeeDefinitionStatus
    FROM onprc_billing.procedureFeeRates pfr

    UNION ALL

    -- Part 2: finalized procedures with no matching active fee definition
    SELECT
        e.Id                            AS id,
        e.date,
        e.project.displayName           AS ProjectBilledTo,
        (SELECT GROUP_CONCAT(DISTINCT a.project.displayName, CHR(10))
         FROM study.assignment a
         WHERE a.Id = e.Id
           AND CAST(e.date AS DATE) >= a.dateOnly
           AND (a.enddate IS NULL OR CAST(e.date AS DATE) <= a.enddateCoalesced)
        )                               AS assignmentAtTime,
        e.chargetype                    AS chargeType,
        e.procedureId.name              AS ProcedureName,
        e.procedureId,
        NULL                            AS chargeId,
        NULL                            AS unitCost,
        -- Same rule as procedureFeeRates: 'N' = no match, blank = match
        CASE
            WHEN e.project IS NULL THEN 'N'
            WHEN e.project.alwaysavailable = true THEN NULL
            WHEN (SELECT COUNT(*)
                  FROM study.assignment a
                  WHERE a.Id = e.Id
                    AND (a.project = e.project OR a.project.protocol = e.project.protocol)
                    AND CAST(e.date AS DATE) >= a.dateOnly
                    AND (a.enddate IS NULL OR CAST(e.date AS DATE) <= a.enddateCoalesced)
                 ) > 0 THEN NULL
            ELSE 'N'
            END                         AS matchesProject,
        e.taskid                        AS taskId,
        'No fee definition'             AS FeeDefinitionStatus
    FROM study.encounters e
    WHERE e.procedureId IS NOT NULL
      AND e.qcstate.publicdata = true
      AND CAST(e.datefinalized AS DATE) >= CAST(StartDate AS DATE)
      AND CAST(e.datefinalized AS DATE) <= CAST(EndDate AS DATE)
      AND NOT EXISTS (
          SELECT 1
          FROM onprc_billing.procedureFeeDefinition p
          WHERE p.procedureId = e.procedureId
            AND p.active = true
            AND (e.chargetype = p.chargetype
                OR (p.chargetype IS NULL
                    AND (e.chargetype IS NULL
                         OR e.chargetype NOT IN ('Not Billable', 'No Charge'))))
            AND (e.assistingstaff = p.assistingstaff
                OR (p.assistingstaff IS NULL AND e.assistingstaff IS NULL))
      )
),

ChargeAssignments AS (
    SELECT
        ap.*,

        CASE
            WHEN COALESCE(ap.assignmentAtTime, '') = '' THEN 0
            ELSE LENGTH(ap.assignmentAtTime)
                     - LENGTH(REPLACE(ap.assignmentAtTime, CHR(10), '')) + 1
            END AS AssignmentsAtCharge,

        CASE
            WHEN ap.ProjectBilledTo IS NULL OR ap.assignmentAtTime IS NULL THEN 0
            WHEN LOCATE(CHR(10) || ap.ProjectBilledTo || CHR(10),
                        CHR(10) || ap.assignmentAtTime || CHR(10)) > 0 THEN 1
            ELSE 0
            END AS BilledProjectActive

    FROM AllProcedures ap
)

SELECT
    ca.id,
    ca.date,
    ca.ProjectBilledTo,
    REPLACE(ca.assignmentAtTime, CHR(10), ', ') AS ProjectsAtCharge,

    CASE
        WHEN ca.AssignmentsAtCharge = 0 THEN 'No Assignment on Charge Date'
        WHEN ca.BilledProjectActive = 1 THEN 'Billing is Correct'
        ELSE 'Billing Needs Review'
        END AS ChargeReview,

    CASE
        WHEN ca.AssignmentsAtCharge > 1 THEN 'Dual Assigned'
        WHEN ca.AssignmentsAtCharge = 1 THEN 'Single Assignment'
        ELSE 'Unassigned'
        END AS AssignmentStatus,

    ca.FeeDefinitionStatus,
    ca.AssignmentsAtCharge,
    ca.chargeType,
    ca.ProcedureName,
    ca.procedureId,
    ca.chargeId,
    ca.unitCost,
    ca.taskId,
    ca.matchesProject

FROM ChargeAssignments ca

WHERE
    (ca.ProjectBilledTo IS NULL
        OR ca.ProjectBilledTo <> '0492')

ORDER BY
    ca.date DESC,
    ca.id;
