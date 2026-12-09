/*
 * Copyright (c) 2022-2026 LabKey Corporation
 *
 * Licensed under the Apache License, Version 2.0: http://www.apache.org/licenses/LICENSE-2.0
 */
-- Query to get active aliases, project and PI details to display in the ART Core Aliases drop down list
-- Created by Kollil: Oct 2021
-- Modified by Kollil: 3/15/22 to show the GL aliases, removed the Project number from the drop down list.
-- The category on the alias table is OHSU GL. There could be other alias that will be used for charges that are not associated with a center project.
-- I hope at some point when this is automated, or when ART core understands they can use the center project for charging.

SELECT alias, alias + ' - ' + COALESCE(investigatorName, 'N/A') as aliasPI
FROM Site.{substitutePath moduleProperty('ONPRC_Billing','BillingContainer_Public')}.onprc_billing_public.aliases
WHERE (budgetstartdate IS NOT NULL AND (budgetEndDate IS NULL OR budgetEndDate >= TIMESTAMPADD('SQL_TSI_DAY', -30, now()) ))



