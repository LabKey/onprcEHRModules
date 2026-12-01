/*
 * Copyright (c) 2022-2026 LabKey Corporation
 *
 * Licensed under the Apache License, Version 2.0: http://www.apache.org/licenses/LICENSE-2.0
 */
select dem.Id,
       max(nhp.date) as date,
       group_concat(DISTINCT dem.species) as species,
       group_concat(DISTINCT nhp.training_type) as training_type,
       group_concat(DISTINCT nhp.training_results) as training_results,
       group_concat(DISTINCT nhp.remark) as remark

from study.demographics dem
    left join onprc_ehr.NHP_Training nhp
on (dem.Id = nhp.Id And nhp.qcstate = 18 And nhp.date in
    (select max(shp.date) from onprc_ehr.NHP_Training shp where shp.Id = nhp.Id))
group by dem.Id