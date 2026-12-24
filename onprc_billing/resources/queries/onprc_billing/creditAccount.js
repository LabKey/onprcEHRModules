/*
 * Copyright (c) 2014-2026 LabKey Corporation
 *
 * Licensed under the Apache License, Version 2.0: http://www.apache.org/licenses/LICENSE-2.0
 */
var ldkUtils = require("ldk/Utils").LDK.Server.Utils;

function beforeInsert(row, errors){
    beforeUpsert(row, errors);
}

function beforeUpdate(row, errors){
    beforeUpsert(row, errors);
}

function beforeUpsert(row, errors){
    if (row.startDate){
        row.startDate = ldkUtils.removeTimeFromDate(row.startDate);
    }

    // store endDate as 23:59 so the record stays active for the whole end day
    if (row.endDate){
        var endOfDay = new Date(ldkUtils.removeTimeFromDate(row.endDate));
        endOfDay.setHours(23, 59, 0, 0);
        row.endDate = endOfDay;
    }
}