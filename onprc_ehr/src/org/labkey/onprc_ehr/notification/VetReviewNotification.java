/*
 * Copyright (c) 2014-2026 LabKey Corporation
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

/*promoting to uat for verification*/
package org.labkey.onprc_ehr.notification;

import org.labkey.api.data.ColumnInfo;
import org.labkey.api.data.CompareType;
import org.labkey.api.data.Container;
import org.labkey.api.data.Results;
import org.labkey.api.data.ResultsImpl;
import org.labkey.api.data.Selector;
import org.labkey.api.data.SimpleFilter;
import org.labkey.api.data.Sort;
import org.labkey.api.data.TableInfo;
import org.labkey.api.data.TableSelector;
import org.labkey.api.ldk.notification.EmailLinks;
import org.labkey.api.ldk.notification.EmailTables;
import org.labkey.api.module.Module;
import org.labkey.api.query.FieldKey;
import org.labkey.api.query.QueryService;
import org.labkey.api.security.User;
import org.labkey.api.util.DOM.Renderable;
import org.labkey.api.util.HtmlString;
import org.labkey.api.util.HtmlStringBuilder;
import org.labkey.api.util.PageFlowUtil;
import org.labkey.api.view.ActionURL;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.labkey.api.util.DOM.Attribute.border;
import static org.labkey.api.util.DOM.Attribute.style;
import static org.labkey.api.util.DOM.TABLE;
import static org.labkey.api.util.DOM.TD;
import static org.labkey.api.util.DOM.TR;
import static org.labkey.api.util.DOM.at;

/**
 * Created by bimber on 9/18/2014.
 */
public class VetReviewNotification extends ColonyAlertsNotification
{
    public VetReviewNotification (Module owner)
    {
        super(owner);
    }

    @Override
    public String getName()
    {
        return "Vet Review Notification";
    }

    @Override
    public String getEmailSubject(Container c)
    {
        return "Vet Alerts: " + getDateTimeFormat(c).format(new Date());
    }

    @Override
    public String getCronString()
    {
        return "0 0 15 * * ?";
    }

    @Override
    public String getScheduleDescription()
    {
        return "daily at 3PM";
    }

    @Override
    public String getDescription()
    {
        return "The report is designed notify vets of any records needing review";
    }

    @Override
    public HtmlString getHtmlBody(Container c, User u)
    {
        HtmlStringBuilder msg = HtmlStringBuilder.of();

        /* remarksWithoutAssignedVet(c, u, msg);*/
        DVMAlopeciaAlert(c,u,msg); //Added by Kolli, March 2026
        vetRecordsUnderReview(c, u, msg);
        animalsWithoutAssignedVet(c, u, msg);


        return msg.getHtmlString();
    }

    /* Added by Kollil 09/22/2025
    When BSU creates a case AND scores the alopecia at either 4 or 5 (only those scores)
    THEN the vet assigned to that animal should receive an alert. Show open cases in last 7 days
    Refer to old tkt # 12523, new tkt # 15401
    */
    private void DVMAlopeciaAlert(final Container c, User u, final HtmlStringBuilder msg)
    {
        TableInfo ti = getStudySchema(c, u).getTable("DVMAlertforAlopeciaCases");

        TableSelector ts = new TableSelector(ti, null, null);
        long total = ts.getRowCount();

        if (total > 0)
        {
            msg.unsafeAppend("<br><b>ALERT: ").append(total).append(" animals found with alopecia score of 4 or 5 with open behavioral case for alopecia in the last 7 days. ");
            msg.append(EmailLinks.link("Click here to view the data in a grid view", getExecuteQueryUrl(c, "study", "DVMAlertforAlopeciaCases", null))).unsafeAppend("</b>\n");
            msg.unsafeAppend("<br>");

            //Display the report in the email
            Set<FieldKey> columns = new HashSet<>();
            columns.add(FieldKey.fromString("Id"));
            columns.add(FieldKey.fromString("Room"));
            columns.add(FieldKey.fromString("Cage"));
            columns.add(FieldKey.fromString("AlertObservationDate"));
            columns.add(FieldKey.fromString("AlopeciaScore"));
            columns.add(FieldKey.fromString("performedby"));
            columns.add(FieldKey.fromString("enteredSincevetReview"));
            columns.add(FieldKey.fromString("AssignedVet"));
            columns.add(FieldKey.fromString("BehaviorCaseOpenDate"));
            columns.add(FieldKey.fromString("VetReviewDueDate"));

            final Map<FieldKey, ColumnInfo> colMap = QueryService.get().getColumns(ti, columns);
            TableSelector ts2 = new TableSelector(ti, colMap.values(), null, new Sort("date"));

            final List<Renderable> rows = new ArrayList<>();
            ts2.forEach(object -> {
                Results rs = new ResultsImpl(object, colMap);
                ActionURL url = getParticipantURL(c, rs.getString("Id"));

                rows.add(TR(TD(at(style, CELL_BORDER), EmailLinks.link(rs.getString("Id"), url)),
                    borderedCells(rs, "Room", "Cage", "AlertObservationDate", "AlopeciaScore", "performedby", "enteredSincevetReview", "AssignedVet", "BehaviorCaseOpenDate", "VetReviewDueDate")));
            });

            msg.append(EmailTables.bordered(List.of("Id", "Room", "Cage", "Alert Observation Date", "Alopecia Score", "Performed by", "Entered Since Vet Review", "Assigned Vet", "Behavior Case Open Date", "Vet Review Due Date"), rows)).unsafeAppend("<br><hr>");
        }
        else {
            msg.unsafeAppend("<b>WARNING: No animals found with alopecia score of 4 or 5 with open behavioral case for alopecia in last 7 days!</b><br><hr>\n");
        }

    }

    public void vetRecordsUnderReview(Container c, User u, final HtmlStringBuilder msg)
    {
        int duration = 7;
        SimpleFilter filter = new SimpleFilter(FieldKey.fromString("earliestRemarkSinceReview"), "-" + duration + "d", CompareType.DATE_LTE);
        doRemarkQuery(c, u, msg, filter, "ALERT: The following animals that have remarks entered at least " + duration + " days ago, but have not yet been reviewed.");
    }

    /*public void remarksWithoutAssignedVet(Container c, User u, final StringBuilder msg);
     {
        SimpleFilter filter = new SimpleFilter(FieldKey.fromString("Id/assignedVet/assignedVet"), null, CompareType.ISBLANK);
        filter.addCondition(FieldKey.fromString("totalRemarksEnteredSinceReview"), 0, CompareType.GT);
        doRemarkQuery(c, u, msg, filter, "ALERT: The following animals that have remarks entered, but the animal is not currently assigned to a vet.");
    }*/

    public void doRemarkQuery(Container c, User u, final HtmlStringBuilder msg, SimpleFilter filter, String header)
    {
        //TableInfo ti = QueryService.get().getUserSchema(u, c, "study").getTable("demographics_AssignedVetNotification");
//        TableInfo ti = QueryService.get().getUserSchema(u, c, "study").getTable("demographics_VetAssignment_Notification");
        //Changed by Kollil on 6/19/2019. Created a new query to get the vet assignment info
        TableInfo ti = QueryService.get().getUserSchema(u, c, "study").getTable("demographics_Vet_Assignment_Alert");
        final Map<FieldKey, ColumnInfo> cols = QueryService.get().getColumns(ti, PageFlowUtil.set(
                FieldKey.fromString("Id"),
                FieldKey.fromString("calculated_status"),
                FieldKey.fromString("earliestRemarkSinceReview"),
                FieldKey.fromString("lastVetReview"),
                FieldKey.fromString("assignedVet")
        ));

        TableSelector ts = new TableSelector(ti, cols.values(), filter, new Sort("Id"));
        final List<Renderable> rows = new ArrayList<>();
        final ActionURL urlBase = getExecuteQueryUrl(c, "study", "demographics", "Vet Review");
        ts.forEach(new Selector.ForEachBlock<>()
        {
            @Override
            public void exec(ResultSet object) throws SQLException
            {
                Results rs = new ResultsImpl(object, cols);

                String vet = rs.getString(FieldKey.fromString("assignedVet"));
                Date lastReview = rs.getDate(FieldKey.fromString("lastVetReview"));
                rows.add(TR(
                    TD(EmailLinks.link(rs.getString(FieldKey.fromString("Id")), urlBase.clone().addParameter("query.Id~eq", rs.getString(FieldKey.fromString("Id"))))),
                    TD(vet == null ? "NONE" : vet),
                    TD(getDateFormat(c).format(rs.getDate(FieldKey.fromString("earliestRemarkSinceReview")))),
                    TD(lastReview == null ? "Never" : getDateFormat(c).format(lastReview)),
                    TD(rs.getString(FieldKey.fromString("calculated_status")))));
            }
        });

        if (!rows.isEmpty())
        {
            msg.unsafeAppend("<b>").append(header).unsafeAppend("</b><br>\n");
            msg.append(TABLE(at(border, 1, style, TABLE_STYLE),
                TR(TD("Id"), TD("Assigned Vet"), TD("Oldest Remark Needing Review"), TD("Last Vet Review"), TD("Status")),
                rows));
            msg.unsafeAppend("<hr>\n\n");
        }
    }

    protected void animalsWithoutAssignedVet(final Container c, User u, final HtmlStringBuilder msg)
    {
        SimpleFilter filter = new SimpleFilter(FieldKey.fromString("calculated_status"), "Alive");
        filter.addCondition(FieldKey.fromString("Id/assignedVet/assignedVet"), null, CompareType.ISBLANK);
        //TableSelector ts = new TableSelector(getStudySchema(c, u).getTable("demographics_AssignedVetNotification"), filter, null);
//        TableSelector ts = new TableSelector(getStudySchema(c, u).getTable("demographics_VetAssignment_Notification"), filter, null);
        //Changed by Kollil on 6/19/2019. Created a new query to get the vet assignment info
        TableSelector ts = new TableSelector(getStudySchema(c, u).getTable("demographics_Vet_Assignment_Alert"), filter, null);
        long count = ts.getRowCount();
        if (count > 0)
        {
            msg.unsafeAppend("<b>WARNING: There are ").append(count).unsafeAppend(" living animals that do not currently have an assigned vet.  Vet assignment is controlled by open cases, project assignment and housing.  This likely means the table governing which vets are assigned to the various locations/projects needs to be updated.</b><br>\n");

            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view the list of animals without an assigned vet", getExecuteQueryUrl(c, "study", "demographics", "By Location", filter))).unsafeAppend("</p>\n");
            msg.unsafeAppend("<p>").append(EmailLinks.link("Click here to view or update the rules governing vet assignment", getExecuteQueryUrl(c, "onprc_ehr", "vet_assignment_summary", null))).unsafeAppend("</p>\n");
            msg.unsafeAppend("<hr>\n");
        }
    }
}