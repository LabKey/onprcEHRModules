/*
 * Copyright (c) 2013-2026 LabKey Corporation
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.labkey.onprc_ehr.notification;

import org.apache.commons.lang3.StringUtils;
import org.labkey.api.data.ColumnInfo;
import org.labkey.api.data.CompareType;
import org.labkey.api.data.Container;
import org.labkey.api.data.Results;
import org.labkey.api.data.SimpleFilter;
import org.labkey.api.data.Sort;
import org.labkey.api.data.TableInfo;
import org.labkey.api.data.TableSelector;
import org.labkey.api.ldk.notification.EmailLinks;
import org.labkey.api.ldk.notification.EmailTables;
import org.labkey.api.module.Module;
import org.labkey.api.query.FieldKey;
import org.labkey.api.query.QueryDefinition;
import org.labkey.api.query.QueryException;
import org.labkey.api.query.QueryService;
import org.labkey.api.query.UserSchema;
import org.labkey.api.security.User;
import org.labkey.api.util.DOM.Renderable;
import org.labkey.api.util.HtmlString;
import org.labkey.api.util.HtmlStringBuilder;
import org.labkey.api.view.ActionURL;

import java.sql.SQLException;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.labkey.api.util.DOM.TD;
import static org.labkey.api.util.DOM.TR;

/**
 * User: bimber
 * Date: 4/26/13
 * Time: 9:09 AM
 */
public class ClinicalAlertsNotification extends ColonyAlertsNotification
{
    public ClinicalAlertsNotification(Module owner)
    {
        super(owner);
    }

    @Override
    public String getName()
    {
        return "Clinical Alerts Notification";
    }

    @Override
    public String getEmailSubject(Container c)
    {
        return "Clinical Alerts: " + getDateTimeFormat(c).format(new Date());
    }

    @Override
    public String getCronString()
    {
        return "0 30 5 ? * MON";
    }

    @Override
    public String getScheduleDescription()
    {
        return "every Monday at 5:30AM";
    }

    @Override
    public String getDescription()
    {
        return "The report is designed alert for any rooms or animals groups with high incidence of clinical problems";
    }

    @Override
    public HtmlString getHtmlBody(Container c, User u)
    {
        HtmlStringBuilder msg = HtmlStringBuilder.of();

        hospitalAnimalsOver30Days(c, u, msg);
        hospitalAnimalsWithoutCase(c, u, msg);
        groupProblemSummary(c, u, msg, 7, 5);
        groupProblemSummary(c, u, msg, 30, 10);
        roomProblemSummary(c, u, msg, 7, 5);
        roomProblemSummary(c, u, msg, 30, 10);

        //Edited by Kollil: 12/18/23
        //Removing this warning per request. Please check tkt # 10276 for details.
        //duplicateCases(c, u, msg);

        return msg.getHtmlString();
    }

    protected void groupProblemSummary(final Container c, User u, final HtmlStringBuilder msg, int interval, double threshold)
    {
        Calendar cal = Calendar.getInstance();
        cal.setTime(new Date());
        cal.add(Calendar.DATE, (-1 * interval));

        UserSchema us = getStudySchema(c, u);
        QueryDefinition qd = us.getQueryDefForTable("animalGroupProblemSummary");
        List<QueryException> errors = new ArrayList<>();
        TableInfo ti = qd.getTable(us, errors, true);
        Map<String, Object> params = new HashMap<>();
        params.put("StartDate", cal.getTime());
        params.put("EndDate", new Date());
        Set<FieldKey> fieldKeys = new HashSet<>();
        fieldKeys.add(FieldKey.fromString("Id"));
        fieldKeys.add(FieldKey.fromString("groupId"));
        fieldKeys.add(FieldKey.fromString("groupId/name"));
        fieldKeys.add(FieldKey.fromString("groupId/majorityLocation/majorityLocation"));
        fieldKeys.add(FieldKey.fromString("category"));
        fieldKeys.add(FieldKey.fromString("totalIds"));
        fieldKeys.add(FieldKey.fromString("totalIdWithProblems"));
        fieldKeys.add(FieldKey.fromString("pctWithProblem"));
        Map<FieldKey, ColumnInfo> cols = QueryService.get().getColumns(ti, fieldKeys);

        SimpleFilter filter = new SimpleFilter(FieldKey.fromString("pctWithProblem"), threshold, CompareType.GT);
        filter.addCondition(FieldKey.fromString("category"), "Routine", CompareType.DOES_NOT_CONTAIN);
        filter.addCondition(FieldKey.fromString("category"), "Other", CompareType.DOES_NOT_CONTAIN);

        try (Results rs = QueryService.get().getSelectBuilder(ti).columns(cols.values()).filter(filter).sort(new Sort("groupId/name")).select(true, params))
        {
            int idx = 0;
            List<Renderable> rows = new ArrayList<>();
            while (rs.next())
            {
                ActionURL url = getExecuteQueryUrl(c, "study", "animalGroupProblemSummary", null);
                url.addParameter("query.param.StartDate", getDateFormat(c).format(cal.getTime()));
                url.addParameter("query.param.EndDate", getDateFormat(c).format(new Date()));
                url.addParameter("query.pctWithProblem~gte", "10");
                url.addParameter("query.category~doesnotcontain", "Routine");
                url.addParameter("query.category~doesnotcontain", "Other");
                if (idx == 0)
                {
                    msg.unsafeAppend("<b>WARNING: The following animal groups have a high incidence of clinical problems (>").append(String.valueOf(threshold)).append("% of animals) in the past ").append(interval).unsafeAppend(" days:</b><br>\n");
                    msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view them", url)).unsafeAppend("<br><br>\n\n");
                }
                idx++;

                String groupName = rs.getString(FieldKey.fromString("groupId/name"));
                String groupLocation = rs.getString(FieldKey.fromString("groupId/majorityLocation/majorityLocation"));
                String category = rs.getString(FieldKey.fromString("category"));
                ActionURL url2 = url.clone().addParameter("query.groupId/name~eq", groupName).addParameter("query.category~eq", category);
                rows.add(TR(
                    TD(groupName),
                    TD(StringUtils.trimToEmpty(groupLocation)),
                    TD(EmailLinks.link(category, url2)),
                    TD(rs.getInt("totalIds")),
                    TD(rs.getInt(FieldKey.fromString("totalIdWithProblems"))),
                    TD(EmailLinks.link(NumberFormat.getInstance().format(rs.getDouble(FieldKey.fromString("pctWithProblem"))) + "%", url2))));
            }

            if (idx > 0)
            {
                msg.append(EmailTables.bordered(List.of("Group", "Majority Location", "Problem Category", "Distinct Animals In Group", "Distinct Animals With Problem", "Percent With Problem"), rows));
                msg.unsafeAppend("<hr>\n\n");
            }
        }
        catch (SQLException e)
        {
            throw new RuntimeException(e);
        }
    }

    protected void roomProblemSummary(final Container c, User u, final HtmlStringBuilder msg, int interval, double threshold)
    {
        Calendar cal = Calendar.getInstance();
        cal.setTime(new Date());
        cal.add(Calendar.DATE, (-1 * interval));

        UserSchema us = getStudySchema(c, u);
        QueryDefinition qd = us.getQueryDefForTable("roomProblemSummary");
        List<QueryException> errors = new ArrayList<>();
        TableInfo ti = qd.getTable(us, errors, true);
        Map<String, Object> params = new HashMap<>();
        params.put("StartDate", cal.getTime());
        params.put("EndDate", new Date());
        Set<FieldKey> fieldKeys = new HashSet<>();
        fieldKeys.add(FieldKey.fromString("Id"));
        fieldKeys.add(FieldKey.fromString("room"));
        fieldKeys.add(FieldKey.fromString("category"));
        fieldKeys.add(FieldKey.fromString("totalIds"));
        fieldKeys.add(FieldKey.fromString("totalIdWithProblems"));
        fieldKeys.add(FieldKey.fromString("pctWithProblem"));
        Map<FieldKey, ColumnInfo> cols = QueryService.get().getColumns(ti, fieldKeys);

        SimpleFilter filter = new SimpleFilter(FieldKey.fromString("pctWithProblem"), threshold, CompareType.GT);
        filter.addCondition(FieldKey.fromString("category"), "Routine", CompareType.DOES_NOT_CONTAIN);
        filter.addCondition(FieldKey.fromString("category"), "Other", CompareType.DOES_NOT_CONTAIN);
        filter.addCondition(FieldKey.fromString("room/area"), "Hospital", CompareType.NEQ);
        filter.addCondition(FieldKey.fromString("totalIdWithProblems"), 2, CompareType.GT);

        try (Results rs = QueryService.get().getSelectBuilder(ti).columns(cols.values()).filter(filter).sort(new Sort("room/sort_order")).select(true, params))
        {
            int idx = 0;
            List<Renderable> rows = new ArrayList<>();
            while (rs.next())
            {
                ActionURL url = getExecuteQueryUrl(c, "study", "roomProblemSummary", null);
                url.addParameter("query.param.StartDate", getDateFormat(c).format(cal.getTime()));
                url.addParameter("query.param.EndDate", getDateFormat(c).format(new Date()));
                url.addParameter("query.pctWithProblem~gte", "10");
                url.addParameter("query.category~doesnotcontain", "Routine");
                url.addParameter("query.category~doesnotcontain", "Other");
                url.addParameter("query.room/area~neq", "Hospital");
                url.addParameter("query.totalIdWithProblems~gt", "2");
                if (idx == 0)
                {
                    msg.unsafeAppend("<b>WARNING: The following non-hospital rooms have a high incidence of clinical problems (>").append(String.valueOf(threshold)).append("% of animals, with at least 2 animals afflicted) in the past ").append(interval).unsafeAppend(" days:</b><br>\n");
                    msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view them", url)).unsafeAppend("<br><br>\n\n");
                }
                idx++;

                String room = rs.getString(FieldKey.fromString("room"));
                String category = rs.getString(FieldKey.fromString("category"));
                ActionURL url2 = url.clone().addParameter("query.room~eq", room).addParameter("query.category~eq", category);
                rows.add(TR(
                    TD(room),
                    TD(EmailLinks.link(category, url2)),
                    TD(rs.getInt("totalIds")),
                    TD(rs.getInt(FieldKey.fromString("totalIdWithProblems"))),
                    TD(EmailLinks.link(NumberFormat.getInstance().format(rs.getDouble(FieldKey.fromString("pctWithProblem"))) + "%", url2))));
            }

            if (idx > 0)
            {
                msg.append(EmailTables.bordered(List.of("Room", "Problem Category", "Distinct Animals In Room", "Distinct Animals With Problem", "Percent With Problem"), rows));
                msg.unsafeAppend("<hr>\n\n");
            }
        }
        catch (SQLException e)
        {
            throw new RuntimeException(e);
        }
    }

    protected void hospitalAnimalsOver30Days(final Container c, User u, final HtmlStringBuilder msg)
    {
        SimpleFilter filter = new SimpleFilter(FieldKey.fromString("Id/curLocation/area"), "Hospital", CompareType.EQUAL);
        filter.addCondition(FieldKey.fromString("Id/curLocation/room/housingType/value"), "Cage Location", CompareType.EQUAL);
        filter.addCondition(FieldKey.fromString("daysInArea"), 30, CompareType.GTE);
        filter.addCondition(FieldKey.fromString("enddate"), null, CompareType.ISBLANK);

        TableInfo ti = getStudySchema(c, u).getTable("Housing");

        TableSelector ts = new TableSelector(ti, Collections.singleton(ti.getColumn("Id")), filter, null);
        long count = ts.getRowCount();
        if (count > 0)
        {
            msg.unsafeAppend("<b>WARNING: There are ").append(count).unsafeAppend(" animals that have been housed in a cage location in the hospital for more than 30 days</b><br>");
            ActionURL url = getExecuteQueryUrl(c, "study", "Housing", "Active Housing");
            url.addParameter("query.Id/curLocation/area~eq", "Hospital");
            url.addParameter("query.Id/curLocation/room/housingType/value~eq", "Cage Location");
            url.addParameter("query.enddate~isblank", "");
            url.addParameter("query.daysInArea~gte", "30");
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view them", url)).unsafeAppend("<br>\n");
            msg.unsafeAppend("<hr>\n");
        }
    }
}
