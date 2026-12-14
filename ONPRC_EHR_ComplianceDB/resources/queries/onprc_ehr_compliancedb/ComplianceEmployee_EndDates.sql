select cds.employeeid,
       cds.requirementname,
       cds.date
from ehr_compliancedb.CompletionDates cds where cds.date < TIMESTAMPADD('SQL_TSI_YEAR',-2,cast(curdate() as date) )
        And cds.date in (select max(date) from ehr_compliancedb.CompletionDates cmp where  cds.employeeid = cmp.employeeid )

