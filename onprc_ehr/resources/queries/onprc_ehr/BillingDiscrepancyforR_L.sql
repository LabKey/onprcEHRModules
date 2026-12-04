/* 2026-12-4 Modification to use Existing Field in ProcedureFeeRates to validate billed to correct project
*/
ITH ChargeAssignments AS (
    SELECT
        pfr.id,
        pfr.date,
        pfr.project.displayName         AS ProjectBilledTo,
        pfr.assignmentAtTime,           -- newline-separated, NULL if none
        pfr.chargeType,
        pfr.procedureId,
        pfr.chargeId,
        pfr.unitCost,
        pfr.matchesProject,
        pfr.taskId,

        -- Number of projects in the list (entries = line breaks + 1)
        CASE
            WHEN COALESCE(pfr.assignmentAtTime, '') = '' THEN 0
            ELSE LENGTH(pfr.assignmentAtTime)
                     - LENGTH(REPLACE(pfr.assignmentAtTime, CHR(10), '')) + 1
            END AS AssignmentsAtCharge,

        -- Is the billed project one of the entries? Wrap both sides in
        -- line breaks so only whole entries match.
        CASE
            WHEN pfr.project IS NULL OR pfr.assignmentAtTime IS NULL THEN 0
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

    ca.AssignmentsAtCharge,
    ca.chargeType,
    ca.procedureId,
    ca.chargeId,
    ca.unitCost,
    ca.taskId,
    ca.matchesProject

FROM ChargeAssignments ca

-- Exclude project 0492; keep charges with no billed project for review.
-- To show only problem rows, add:
--   AND (ca.BilledProjectActive = 0 OR ca.AssignmentsAtCharge > 1)
WHERE
    (ca.ProjectBilledTo IS NULL
        OR ca.ProjectBilledTo <> '0492')

ORDER BY
    ca.date DESC,
    ca.id;