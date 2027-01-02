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
import org.labkey.api.ldk.notification.EmailTables;
import org.labkey.api.module.Module;
import org.labkey.api.query.FieldKey;
import org.labkey.api.query.QueryService;
import org.labkey.api.security.User;
import org.labkey.api.util.DOM.Renderable;
import org.labkey.api.util.HtmlString;
import org.labkey.api.util.HtmlStringBuilder;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Date;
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
public class ClinicalRoundsNotification extends ColonyAlertsNotification
{
    public ClinicalRoundsNotification(Module owner)
    {
        super(owner);
    }

    @Override
    public String getName()
    {
        return "Clinical Rounds Notification";
    }

    @Override
    public String getEmailSubject(Container c)
    {
        return "Clinical Alerts: " + getDateTimeFormat(c).format(new Date());
    }

    @Override
    public String getCronString()
    {
        return "0 0 15 * * ?";
    }

    @Override
    public String getScheduleDescription()
    {
        return "every day at 3PM";
    }

    @Override
    public String getDescription()
    {
        return "The report is designed alert if there are any animals without rounds observations entered or lacking vet review";
    }

    @Override
    public HtmlString getHtmlBody(Container c, User u)
    {
        HtmlStringBuilder msg = HtmlStringBuilder.of();

        //Edited by Kollil: 12/18/23
        //Removing this warning per request. Please check tkt # 10276 for details.
        //duplicateCases(c, u, msg);
        animalsWithoutRounds(c, u, msg);
        //animalsWithoutVetReview(c, u, msg);

        return msg.getHtmlString();
    }

    protected void animalsWithoutRounds(final Container c, User u, final HtmlStringBuilder msg)
    {
        SimpleFilter filter = new SimpleFilter(FieldKey.fromString("daysSinceLastRounds"), 0, CompareType.GT);
        filter.addCondition(FieldKey.fromString("isActive"), true, CompareType.EQUAL);
        filter.addCondition(FieldKey.fromString("category"), "Clinical", CompareType.EQUAL);
        filter.addCondition(FieldKey.fromString("Id/demographics/calculated_status"), "Alive", CompareType.EQUAL);

        TableInfo ti = getStudySchema(c, u).getTable("cases");
        Set<FieldKey> keys = new HashSet<>();
        keys.add(FieldKey.fromString("Id"));
        keys.add(FieldKey.fromString("Id/curLocation/room"));
        keys.add(FieldKey.fromString("Id/curLocation/cage"));
        keys.add(FieldKey.fromString("daysSinceLastRounds"));
        keys.add(FieldKey.fromString("assignedvet/DisplayName"));
        keys.add(FieldKey.fromString("allProblemCategories"));
        final Map<FieldKey, ColumnInfo> cols = QueryService.get().getColumns(ti, keys);

        TableSelector ts = new TableSelector(ti, cols.values(), filter, new Sort("Id/curLocation/room_sortValue,Id/curLocation/cage_sortValue"));
        long count = ts.getRowCount();
        if (count > 0)
        {
            msg.unsafeAppend("<b>WARNING: There are ").append(count).unsafeAppend(" active cases that do not have obs entered today.</b><br>");
            final List<Renderable> rows = new ArrayList<>();

            ts.forEach(new Selector.ForEachBlock<>()
            {
                @Override
                public void exec(ResultSet object) throws SQLException
                {
                    Results rs = new ResultsImpl(object, cols);
                    String room = rs.getString(FieldKey.fromString("Id/curLocation/room"));
                    String vet = rs.getString(FieldKey.fromString("assignedvet/DisplayName"));
                    String problems = rs.getString(FieldKey.fromString("allProblemCategories"));
                    rows.add(TR(
                        TD(room == null ? "None" : room),
                        TD(rs.getString(FieldKey.fromString("Id/curLocation/cage"))),
                        TD(rs.getString(FieldKey.fromString("Id"))),
                        TD(vet == null ? "None" : vet),
                        TD(problems == null ? "None" : problems),
                        TD(rs.getString(FieldKey.fromString("daysSinceLastRounds")))));
                }
            });

            msg.append(EmailTables.bordered(List.of("Room", "Cage", "Id", "Assigned Vet", "Problem(s)", "Days Since Last Rounds"), rows));
            msg.unsafeAppend("<hr>\n");
        }
    }

    protected void animalsWithoutVetReview(final Container c, User u, final HtmlStringBuilder msg)
    {
        SimpleFilter filter = new SimpleFilter(FieldKey.fromString("daysSinceLastVetReview"), 7, CompareType.GT);
        filter.addCondition(FieldKey.fromString("isActive"), true, CompareType.EQUAL);
        filter.addCondition(FieldKey.fromString("category"), "Clinical", CompareType.EQUAL);

        TableInfo ti = getStudySchema(c, u).getTable("cases");
        Set<FieldKey> keys = new HashSet<>();
        keys.add(FieldKey.fromString("Id"));
        keys.add(FieldKey.fromString("Id/curLocation/room"));
        keys.add(FieldKey.fromString("Id/curLocation/cage"));
        keys.add(FieldKey.fromString("daysSinceLastVetReview"));
        keys.add(FieldKey.fromString("assignedvet/DisplayName"));
        keys.add(FieldKey.fromString("allProblemCategories"));
        final Map<FieldKey, ColumnInfo> cols = QueryService.get().getColumns(ti, keys);

        TableSelector ts = new TableSelector(ti, cols.values(), filter, new Sort("Id/curLocation/room_sortValue,Id/curLocation/cage_sortValue"));
        long count = ts.getRowCount();
        if (count > 0)
        {
            msg.unsafeAppend("<b>WARNING: There are ").append(count).unsafeAppend(" active cases that have not been vet reviewed in the past 7 days.</b><br>");
            final List<Renderable> rows = new ArrayList<>();

            ts.forEach(new Selector.ForEachBlock<>()
            {
                @Override
                public void exec(ResultSet object) throws SQLException
                {
                    Results rs = new ResultsImpl(object, cols);
                    String room = rs.getString(FieldKey.fromString("Id/curLocation/room"));
                    String vet = rs.getString(FieldKey.fromString("assignedvet/DisplayName"));
                    String problems = rs.getString(FieldKey.fromString("allProblemCategories"));
                    rows.add(TR(
                        TD(room == null ? "None" : room),
                        TD(rs.getString(FieldKey.fromString("Id/curLocation/cage"))),
                        TD(rs.getString(FieldKey.fromString("Id"))),
                        TD(vet == null ? "None" : vet),
                        TD(problems == null ? "None" : problems),
                        TD(rs.getString(FieldKey.fromString("daysSinceLastVetReview")))));
                }
            });

            msg.append(EmailTables.bordered(List.of("Room", "Cage", "Id", "Assigned Vet", "Problem(s)", "Days Since last Vet Review"), rows));
            msg.unsafeAppend("<hr>\n");
        }
    }
}
