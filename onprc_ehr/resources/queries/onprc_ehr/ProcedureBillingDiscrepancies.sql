/*Update removed 2 field At Requestor ask*/
PARAMETERS(StartDate TIMESTAMP, EndDate TIMESTAMP)

WITH ChargeAssignments AS (
    SELECT
        pfr.id,
        pfr.date,
        pfr.project.displayName         AS ProjectBilledTo,
        pfr.assignmentAtTime,
        pfr.chargeType,
        COALESCE(pfr.procedureId.name, pfr.item) AS ProcedureName,
        pfr.taskId,

        CASE
            WHEN COALESCE(pfr.assignmentAtTime, '') = '' THEN 0
            ELSE LENGTH(pfr.assignmentAtTime)
                     - LENGTH(REPLACE(pfr.assignmentAtTime, CHR(10), '')) + 1
            END AS AssignmentsAtCharge,

        CASE
            WHEN pfr.project.displayName IS NULL OR pfr.assignmentAtTime IS NULL THEN 0
            WHEN LOCATE(CHR(10) || pfr.project.displayName || CHR(10),
                        CHR(10) || pfr.assignmentAtTime || CHR(10)) > 0 THEN 1
            ELSE 0
            END AS BilledProjectActive

    FROM onprc_billing.procedureFeeRates pfr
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

    ca.chargeType,
    ca.ProcedureName,
    ca.taskId

FROM ChargeAssignments ca

WHERE
    (ca.ProjectBilledTo IS NULL
        OR ca.ProjectBilledTo <> '0492')

ORDER BY
    ca.date DESC,
    ca.id