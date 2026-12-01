/*
=====================================================================
 Query Name      : BillingDiscrepancyforR_L
                   (formerly GJ_BillingDiscrepanciesRL)
 Schema          : onprc_ehr
 Report          : R&L Report - billing review
 Issue / Ticket  : EHR Issue 11870
 Author          : jonesga
 Created         : 2026-07-15
 Last Modified   : 2026-12-01  Assignment is now evaluated as of each
                               charge's date (was: today's assignment)
 Status          : Logic revised 2026-12-01; needs re-review in Test F
                   (prior version reviewed 2026-10-07)
Load to Test f for vcalidation


 PURPOSE
   Lists procedure charges from onprc_billing.procedureFeeRates and
   flags each one for billing review by checking whether the project
   the charge was billed to was an active assignment for that animal
   ON THE DATE OF THE CHARGE. Also reports how many projects the
   animal was assigned to on that date (dual assignment).

 SOURCES
   onprc_billing.procedureFeeRates  - one row per procedure charge
   study.assignment                 - animal-to-project assignments
                                      (date = start, enddate = release)

 HOW "ACTIVE ON THE CHARGE DATE" IS DEFINED
   An assignment is active for a charge when, comparing calendar
   dates only (times ignored):
       assignment start date   <= charge date
   AND (assignment end date IS NULL OR assignment end date >= charge date)
   The release (end) date counts as still assigned. To treat the
   release day as off-project, change ">=" to ">" in all three
   subqueries in ChargeAssignments.

 OUTPUT COLUMNS (one row per charge)
   id                Animal Id
   date              Date of the procedure charge
   ProjectBilledTo   Project the charge was billed to (display name)
   ProjectsAtCharge  Comma-separated list of projects the animal was
                     assigned to on the charge date
                     (replaces CurrentProject from the prior version)
   ChargeReview      'Billing is Correct'
                         Billed project was active on the charge date
                     'Billing Needs Review'
                         Animal had assignment(s) on the charge date,
                         but not to the billed project
                     'No Assignment on Charge Date'
                         Animal had no active assignment that day
                         (previously reported as 'Billing is Correct')
   AssignmentStatus  'Dual Assigned'     - >1 project on charge date
                     'Single Assignment' - exactly 1 project
                     'Unassigned'        - no project
   AssignmentsAtCharge  Number of distinct projects on the charge date
   chargeType, procedureId, chargeId, unitCost, taskId
                     Passed through from procedureFeeRates
   matchesProject    Billing module's own project-match flag, kept for
                     comparison with ChargeReview during Test F review

 FILTERS
   Excludes charges billed to project 0492.
   Charges with no billed project (NULL) are INCLUDED so they can be
   reviewed (the prior version silently excluded them).

 NOTES
   - Project comparison uses the project key, not the display name.
   - Each charge appears exactly once; assignment details are computed
     with per-charge subqueries rather than a join, so dual-assigned
     animals do not duplicate charges.
   - LabKey ignores ORDER BY in a saved query unless a LIMIT is
     present; grid sorting is controlled by the view.
=====================================================================
*/

/*-------------------------------------------------------------------
  ChargeAssignments
  One row per procedure charge, with three per-charge subqueries
  against study.assignment, each limited to the same animal and to
  assignments active on the charge date:
    AssignmentsAtCharge - number of distinct projects that day
    BilledProjectActive - > 0 if the billed project was one of them
    ProjectsAtCharge    - readable list of those projects
-------------------------------------------------------------------*/
WITH ChargeAssignments AS (
    SELECT
        pfr.id,
        pfr.date,
        pfr.project                     AS BilledProject,
        pfr.project.displayName         AS ProjectBilledTo,
        pfr.chargeType,
        pfr.procedureId,
        pfr.chargeId,
        pfr.unitCost,
        pfr.matchesProject,
        pfr.taskId,

        -- Distinct projects the animal was assigned to on the charge date
        (SELECT COUNT(DISTINCT a.project)
         FROM study.assignment a
         WHERE a.Id = pfr.id
           AND CAST(a.date AS DATE) <= CAST(pfr.date AS DATE)
           AND (a.enddate IS NULL
             OR CAST(a.enddate AS DATE) >= CAST(pfr.date AS DATE))
        ) AS AssignmentsAtCharge,

        -- Was the billed project active for the animal on the charge date?
        (SELECT COUNT(*)
         FROM study.assignment a
         WHERE a.Id = pfr.id
           AND a.project = pfr.project
           AND CAST(a.date AS DATE) <= CAST(pfr.date AS DATE)
           AND (a.enddate IS NULL
             OR CAST(a.enddate AS DATE) >= CAST(pfr.date AS DATE))
        ) AS BilledProjectActive,

        -- Display list of projects active on the charge date
        (SELECT GROUP_CONCAT(DISTINCT a.project.displayName, ', ')
         FROM study.assignment a
         WHERE a.Id = pfr.id
           AND CAST(a.date AS DATE) <= CAST(pfr.date AS DATE)
           AND (a.enddate IS NULL
             OR CAST(a.enddate AS DATE) >= CAST(pfr.date AS DATE))
        ) AS ProjectsAtCharge

    FROM onprc_billing.procedureFeeRates pfr
)

/*-------------------------------------------------------------------
  Final result
  Classifies each charge and applies the 0492 exclusion.
-------------------------------------------------------------------*/
SELECT
    ca.id,
    ca.date,
    --pfr.date as AttheTImeAssignent,

    ca.ProjectBilledTo,
    ca.ProjectsAtCharge,

    -- Billed project vs. assignments active on the charge date
    CASE
        WHEN ca.AssignmentsAtCharge = 0 THEN 'No Assignment on Charge Date'
        WHEN ca.BilledProjectActive > 0 THEN 'Billing is Correct'
        ELSE 'Billing Needs Review'
        END AS ChargeReview,

    -- Number of projects the animal held on the charge date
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
-- To show only problem rows, add after the closing parenthesis:
--   AND (ca.BilledProjectActive = 0 OR ca.AssignmentsAtCharge > 1)
WHERE
    (ca.ProjectBilledTo IS NULL
        OR ca.ProjectBilledTo <> '0492')

ORDER BY
    ca.date DESC,
    ca.id;
