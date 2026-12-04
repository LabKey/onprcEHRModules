/*
 Query Name : BillingDiscrepancyforR_L
 Schema     : onprc_ehr
 Ticket     : EHR Issue 11870
 Author     : jonesga
 Modified   : 2026-12-04  Uses procedureFeeRates.assignmentAtTime in place
                          of per-charge study.assignment subqueries

 Flags procedure charges whose billed project was not an active
 assignment for the animal on the charge date.

 Notes:
 - assignmentAtTime is a newline-separated list of project display names
   active on the charge date (release day counts as assigned). Matching
   is by display name, not project key.
 - Line breaks wrap both sides of the LOCATE so only whole entries match
   (0492 will not match 04921).
 - Charges with no billed project are kept; project 0492 is excluded.
*/

WITH ChargeAssignments AS (
    SELECT
        pfr.id,
        pfr.date,
        pfr.project.displayName         AS ProjectBilledTo,
        pfr.assignmentAtTime,
        pfr.chargeType,
        pfr.procedureId,
        pfr.chargeId,
        pfr.unitCost,
        pfr.matchesProject,
        pfr.taskId,

        CASE
            WHEN COALESCE(pfr.assignmentAtTime, '') = '' THEN 0
            ELSE LENGTH(pfr.assignmentAtTime)
                     - LENGTH(REPLACE(pfr.assignmentAtTime, CHR(10), '')) + 1
            END AS AssignmentsAtCharge,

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

WHERE
    (ca.ProjectBilledTo IS NULL
        OR ca.ProjectBilledTo <> '0492')

ORDER BY
    ca.date DESC,
    ca.id;
