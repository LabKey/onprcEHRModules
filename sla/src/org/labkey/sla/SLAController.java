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

package org.labkey.sla;

import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.NotNull;
import org.json.JSONObject;
import org.labkey.api.action.ApiResponse;
import org.labkey.api.action.ApiSimpleResponse;
import org.labkey.api.action.ConfirmAction;
import org.labkey.api.action.ExportAction;
import org.labkey.api.action.MutatingApiAction;
import org.labkey.api.action.ReadOnlyApiAction;
import org.labkey.api.action.SpringActionController;
import org.labkey.api.data.Container;
import org.labkey.api.data.ContainerManager;
import org.labkey.api.data.DbScope;
import org.labkey.api.data.PropertyManager;
import org.labkey.api.data.PropertyManager.WritablePropertyMap;
import org.labkey.api.data.SimpleFilter;
import org.labkey.api.data.TableInfo;
import org.labkey.api.data.TableSelector;
import org.labkey.api.query.FieldKey;
import org.labkey.api.security.AdminConsoleAction;
import org.labkey.api.security.MemberType;
import org.labkey.api.security.RequiresPermission;
import org.labkey.api.security.SecurityManager;
import org.labkey.api.security.User;
import org.labkey.api.security.UserManager;
import org.labkey.api.security.permissions.AdminOperationsPermission;
import org.labkey.api.security.permissions.AdminPermission;
import org.labkey.api.security.permissions.InsertPermission;
import org.labkey.api.security.permissions.ReadPermission;
import org.labkey.api.settings.LookAndFeelProperties;
import org.labkey.api.util.ConfigurationException;
import org.labkey.api.util.DOM;
import org.labkey.api.util.HtmlString;
import org.labkey.api.util.HtmlStringBuilder;
import org.labkey.api.util.MailHelper;
import org.labkey.api.util.MimeMap.MimeType;
import org.labkey.api.util.PageFlowUtil;
import org.labkey.api.util.logging.LogHelper;
import org.labkey.api.view.ActionURL;
import org.labkey.api.view.HtmlView;
import org.labkey.sla.etl.ETL;
import org.labkey.sla.etl.ETLRunnable;
import org.labkey.sla.model.IACUCProject;
import org.labkey.sla.model.Investigator;
import org.labkey.sla.model.PurchaseDetails;
import org.labkey.sla.model.PurchaseDraftForm;
import org.labkey.sla.model.PurchaseForm;
import org.labkey.sla.model.Requestor;
import org.labkey.sla.model.Vendor;
import org.springframework.validation.BindException;
import org.springframework.validation.Errors;
import org.springframework.web.servlet.ModelAndView;

import java.io.File;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;

import static org.labkey.api.util.DOM.A;
import static org.labkey.api.util.DOM.Attribute.href;
import static org.labkey.api.util.DOM.at;


public class SLAController extends SpringActionController
{
//    Added by kolli, 5/25
//    private static final Logger _log = LogManager.getLogger(SLAController.class);

    private static final DefaultActionResolver _actionResolver = new DefaultActionResolver(SLAController.class);

    public SLAController()
    {
        setActionResolver(_actionResolver);
    }

    @RequiresPermission(AdminPermission.class)
    public static class RunEtlAction extends MutatingApiAction<Object>
    {
        @Override
        public ApiResponse execute(Object form, BindException errors)
        {
            ETL.run();
            return new ApiSimpleResponse("success", true);
        }
    }

    @RequiresPermission(AdminOperationsPermission.class)
    public static class ValidateEtlAction extends ConfirmAction<ValidateEtlSyncForm>
    {
        @Override
        public boolean handlePost(ValidateEtlSyncForm form, BindException errors) throws Exception
        {
            ETLRunnable runnable = new ETLRunnable();
            runnable.validateEtlSync(form.isAttemptRepair());
            return true;
        }

        @Override
        public ModelAndView getConfirmView(ValidateEtlSyncForm form, BindException errors) throws Exception
        {
            HtmlStringBuilder html = HtmlStringBuilder.of()
                    .unsafeAppend("The following text describes the results of comparing the LabKey data with the MSSQL records from the production instance on the same server as this DB instance.  Clicking OK will cause the system to attempt to repair any differences.  Please do this very carefully.<br>")
                    .unsafeAppend("<br><br>");

            ETLRunnable runnable = new ETLRunnable();
            HtmlString msg = runnable.validateEtlSync(false);
            if (msg != null)
                html.append(msg);
            else
                html.unsafeAppend("There are no discrepancies<br>");

            return new HtmlView(html.getHtmlString());
        }

        @Override
        public void validateCommand(ValidateEtlSyncForm form, Errors errors)
        {

        }

        @Override
        public @NotNull ActionURL getSuccessURL(ValidateEtlSyncForm form)
        {
            return getContainer().getStartURL(getUser());
        }
    }

    public static class ValidateEtlSyncForm
    {
        private boolean _attemptRepair = false;

        public boolean isAttemptRepair()
        {
            return _attemptRepair;
        }

        public void setAttemptRepair(boolean attemptRepair)
        {
            _attemptRepair = attemptRepair;
        }
    }

    @RequiresPermission(AdminPermission.class)
    public static class SetEtlDetailsAction extends MutatingApiAction<EtlAdminForm>
    {
        @Override
        public ApiResponse execute(EtlAdminForm form, BindException errors)
        {
            Map<String, Object> resultProperties = new HashMap<>();

            WritablePropertyMap configMap = PropertyManager.getWritableProperties(ETLRunnable.CONFIG_PROPERTY_DOMAIN, true);

            boolean shouldReschedule = false;
            if (form.getLabkeyUser() != null)
                configMap.put("labkeyUser", form.getLabkeyUser());

            if (form.getLabkeyContainer() != null)
                configMap.put("labkeyContainer", form.getLabkeyContainer());

            if (form.getJdbcUrl() != null)
                configMap.put("jdbcUrl", form.getJdbcUrl());

            if (form.getJdbcDriver() != null)
                configMap.put("jdbcDriver", form.getJdbcDriver());

            if (form.getRunIntervalInMinutes() != null)
            {
                String oldValue = configMap.get("runIntervalInMinutes");
                if (!form.getRunIntervalInMinutes().equals(oldValue))
                    shouldReschedule = true;

                configMap.put("runIntervalInMinutes", form.getRunIntervalInMinutes());
            }

            if (form.getEtlStatus() != null)
                configMap.put("etlStatus", form.getEtlStatus().toString());

            configMap.save();

            WritablePropertyMap rowVersionMap = PropertyManager.getWritableProperties(ETLRunnable.ROWVERSION_PROPERTY_DOMAIN, true);
            WritablePropertyMap timestampMap = PropertyManager.getWritableProperties(ETLRunnable.TIMESTAMP_PROPERTY_DOMAIN, true);

            if (form.getTimestamps() != null)
            {
                JSONObject json = new JSONObject(form.getTimestamps());
                for (String key : rowVersionMap.keySet())
                {
                    if (json.get(key) != null)
                    {
                        //this key corresponds to the rowId of the row in the etl_runs table
                        int value = json.getInt(key);
                        if (value == -1)
                        {
                            rowVersionMap.put(key, null);
                            timestampMap.put(key, null);
                        }
                        else
                        {
                            TableInfo ti = SLASchema.getInstance().getSchema().getTable(SLASchema.TABLE_ETL_RUNS);
                            TableSelector ts = new TableSelector(ti, new SimpleFilter(FieldKey.fromString("rowid"), value), null);
                            Map<String, Object>[] rows = ts.getMapArray();
                            if (rows.length != 1)
                                continue;

                            rowVersionMap.put(key, (String)rows[0].get("rowversion"));
                            long date = ((Date)rows[0].get("date")).getTime();
                            timestampMap.put(key, Long.toString(date));
                        }
                    }
                }
                rowVersionMap.save();
                timestampMap.save();
            }

            //if config was changed and the ETL is current scheduled to run, we need to restart it
            if (form.getEtlStatus() && shouldReschedule)
            {
                ETL.stop();
                ETL.start(0);
            }
            else
            {
                if (form.getEtlStatus())
                    ETL.start(0);
                else
                    ETL.stop();
            }

            resultProperties.put("success", true);

            return new ApiSimpleResponse(resultProperties);
        }
    }

    public static class EtlAdminForm
    {
        private Boolean etlStatus;
        private String config;
        private String timestamps;
        private String labkeyUser;
        private String labkeyContainer;
        private String jdbcUrl;
        private String jdbcDriver;
        private String runIntervalInMinutes;

        public Boolean getEtlStatus()
        {
            return etlStatus;
        }

        public void setEtlStatus(Boolean etlStatus)
        {
            this.etlStatus = etlStatus;
        }

        public String getConfig()
        {
            return config;
        }

        public void setConfig(String config)
        {
            this.config = config;
        }

        public String getTimestamps()
        {
            return timestamps;
        }

        public void setTimestamps(String timestamps)
        {
            this.timestamps = timestamps;
        }

        public String getLabkeyUser()
        {
            return labkeyUser;
        }

        public void setLabkeyUser(String labkeyUser)
        {
            this.labkeyUser = labkeyUser;
        }

        public String getLabkeyContainer()
        {
            return labkeyContainer;
        }

        public void setLabkeyContainer(String labkeyContainer)
        {
            this.labkeyContainer = labkeyContainer;
        }

        public String getJdbcUrl()
        {
            return jdbcUrl;
        }

        public void setJdbcUrl(String jdbcUrl)
        {
            this.jdbcUrl = jdbcUrl;
        }

        public String getJdbcDriver()
        {
            return jdbcDriver;
        }

        public void setJdbcDriver(String jdbcDriver)
        {
            this.jdbcDriver = jdbcDriver;
        }

        public String getRunIntervalInMinutes()
        {
            return runIntervalInMinutes;
        }

        public void setRunIntervalInMinutes(String runIntervalInMinutes)
        {
            this.runIntervalInMinutes = runIntervalInMinutes;
        }
    }

    @AdminConsoleAction
    public class ShowEtlLogAction extends ExportAction
    {
        @Override
        public void export(Object o, HttpServletResponse response, BindException errors) throws Exception
        {
            PageFlowUtil.streamLogFile(response, 0, getLogFile("sla-etl.log"));
        }
    }

    private File getLogFile(String name)
    {
        return new File(LogHelper.getLabKeyLogDir(), name);
    }

    @RequiresPermission(AdminPermission.class)
    public static class GetEtlDetailsAction extends ReadOnlyApiAction<Object>
    {
        @Override
        public ApiResponse execute(Object form, BindException errors)
        {
            Map<String, Object> resultProperties = new HashMap<>();
            resultProperties.put("enabled", ETL.isEnabled());
            resultProperties.put("active", ETL.isRunning());
            resultProperties.put("scheduled", ETL.isScheduled());
            resultProperties.put("nextSync", ETL.nextSync());
            resultProperties.put("cannotTruncate", ETLRunnable.CANNOT_TRUNCATE);

            String[] etlConfigKeys = {"labkeyUser", "labkeyContainer", "jdbcUrl", "jdbcDriver", "runIntervalInMinutes"};

            resultProperties.put("configKeys", etlConfigKeys);
            resultProperties.put("config", PropertyManager.getProperties(ETLRunnable.CONFIG_PROPERTY_DOMAIN));
            resultProperties.put("rowversions", PropertyManager.getProperties(ETLRunnable.ROWVERSION_PROPERTY_DOMAIN));
            Map<String, String> map = PropertyManager.getProperties(ETLRunnable.TIMESTAMP_PROPERTY_DOMAIN);
            Map<String, Date> timestamps = new TreeMap<>();
            for (String key : map.keySet())
            {
                timestamps.put(key, new Date(Long.parseLong(map.get(key))));
            }
            resultProperties.put("timestamps", timestamps);

            return new ApiSimpleResponse(resultProperties);
        }
    }

    @RequiresPermission(InsertPermission.class)
    public static class SendPurchaseOrderNotificationAction extends MutatingApiAction<PurchaseOrderEmailForm>
    {
        private static final Set<String> ACTIONS = Set.of("SUBMITTED", "UPDATED");

        private PurchaseForm _order;
        private Requestor _requestor;
        private Vendor _vendor;

        @Override
        public void validateForm(PurchaseOrderEmailForm form, Errors errors)
        {
            if (!ACTIONS.contains(form.getAction()))
            {
                errors.reject(ERROR_MSG, "Invalid action. Expected one of: " + ACTIONS);
                return;
            }

            if (StringUtils.isBlank(form.getObjectId()))
            {
                errors.reject(ERROR_MSG, "No purchase order objectId provided.");
                return;
            }

            _order = SLAManager.get().getPurchaseOrder(getContainer(), form.getObjectId());
            if (_order == null)
            {
                errors.reject(ERROR_MSG, "No purchase order found for objectId: " + form.getObjectId());
                return;
            }

            _requestor = SLAManager.get().getRequestor(getContainer(), _order.getRequestorid());
            if (_requestor == null)
                errors.reject(ERROR_MSG, "No requestor found for purchase order: " + _order.getRowid());

            _vendor = SLAManager.get().getVendor(getContainer(), _order.getVendorid());
            if (_vendor == null)
                errors.reject(ERROR_MSG, "No vendor found for purchase order: " + _order.getRowid());
        }

        @Override
        public Object execute(PurchaseOrderEmailForm form, BindException errors) throws Exception
        {
            ApiSimpleResponse response = new ApiSimpleResponse();
            DateFormat df = new SimpleDateFormat("MM/dd/yyyy");

            PurchaseForm order = _order;
            Requestor requestor = _requestor;
            User requestUser = UserManager.getUser(requestor.getUserid());
            Vendor vendor = _vendor;

            IACUCProject project = SLAManager.get().getProject(order.getProject());
            String projectDisplay = "";
            String investigatorDisplay = "";
            String projectNum ="";
            if (project != null)
            {
                projectDisplay = project.getTitle() + " (" + project.getName() + ")";
                projectNum = project.getName();

//                _log.error("Inv Id from project: " + project.getInvestigatorid());
                Investigator investigator = SLAManager.get().getInvestigator(project.getInvestigatorid());
//                _log.error("Inv Id from SLAManager: " + investigator);

                if (investigator != null)
                    investigatorDisplay = investigator.getFirstname() + " " + investigator.getLastname();
//                    _log.error("Inv names: " + investigator.getFirstname() + " " + investigator.getLastname());
            }

            // first look for the SLA Admin group as a Project Group, and then look in the Site Groups
            String slaAdminGroupName = SLAManager.get().getModuleProperty("SLAAdminGroupName").getEffectiveValue(getContainer());
            Integer slaAdminGroupId = SecurityManager.getGroupId(getContainer().getProject(), slaAdminGroupName, false);
            if (slaAdminGroupId == null)
                slaAdminGroupId = SecurityManager.getGroupId(ContainerManager.getRoot(), slaAdminGroupName, false);

            List<User> slaAdminUsers = new ArrayList<>();
            if (slaAdminGroupId != null)
            {
                slaAdminUsers.addAll(SecurityManager.getAllGroupMembers(SecurityManager.getGroup(slaAdminGroupId), MemberType.ACTIVE_USERS, true));
            }

            ActionURL url = new ActionURL("sla", "reviewPurchaseOrder", getContainer()).addParameter("rowId", order.getRowid());
            String subject = "SLA Purchase Order " + (form.getAction().equals("SUBMITTED") ? "Submitted" : "Updated") + ". Project: " + projectNum + ", Requestor: " + requestor.getFirstname() + " " + requestor.getLastname();
            HtmlStringBuilder msgHtml = HtmlStringBuilder.of()
                    .unsafeAppend("A SMALL LAB ANIMAL PURCHASE ORDER HAS BEEN ").append(form.getAction()).unsafeAppend("!<br/><br/>")
                    .unsafeAppend("The order included the following information:<br/>")
                    .unsafeAppend("IACUC PROJECT: ").append(projectDisplay).append(HtmlString.BR)
                    .unsafeAppend("PRIMARY INVESTIGATOR: ").append(investigatorDisplay).append(HtmlString.BR)
                    .unsafeAppend("REQUESTOR: ").append(requestor.getFirstname() + " " + requestor.getLastname()).append(HtmlString.BR)
                    .unsafeAppend("REQUESTOR PHONE: ").append(Objects.toString(requestor.getPhone(), ""))
                    .unsafeAppend("  REQUESTOR EMAIL: ").append(requestUser != null ? requestUser.getEmail() : requestor.getEmail()).append(HtmlString.BR)
                    .unsafeAppend("VENDOR NAME: ").append(vendor.getName()).append(HtmlString.BR);
            if (order.getHousingconfirmed() != null && order.getHousingconfirmed() == 3)
                msgHtml.unsafeAppend("HOUSING AVAILABILITY: Denied<br/>");
            msgHtml.append(HtmlString.BR);

            for (PurchaseDetails orderDetail : order.getPurchaseDetails())
            {
                msgHtml.unsafeAppend("The following purchase order has been ").append(getOrderDetailStatus(order, orderDetail)).unsafeAppend(".<br/>")
                        .unsafeAppend("SPECIES: ").append(Objects.toString(orderDetail.getSpecies(), ""))
                        .unsafeAppend("  SEX: ").append(Objects.toString(orderDetail.getGender(), ""))
                        .unsafeAppend("  STRAIN or STOCK NUM: ").append(Objects.toString(orderDetail.getStrain(), "")).append(HtmlString.BR)
                        .unsafeAppend("AGE: ").append(Objects.toString(orderDetail.getAge(), ""))
                        .unsafeAppend("  WEIGHT: ").append(Objects.toString(orderDetail.getWeight(), ""))
                        .unsafeAppend("  GESTATION: ").append(Objects.toString(orderDetail.getGestation(), "")).append(HtmlString.BR)
                        .unsafeAppend("NUM OF ANIMALS ORDERED: ").append(Objects.toString(orderDetail.getAnimalsordered(), ""));
                if (orderDetail.getAnimalsreceived() != null)
                    msgHtml.unsafeAppend(" NUM OF ANIMALS RECEIVED: ").append(Objects.toString(orderDetail.getAnimalsreceived()));
                msgHtml.append(HtmlString.BR)
                        .unsafeAppend("EXPECTED ARRIVAL DATE: ").append(orderDetail.getExpectedarrivaldate() != null ? df.format(orderDetail.getExpectedarrivaldate()) : "").append(HtmlString.BR)
                        .unsafeAppend("  REQUESTED ARRIVAL DATE: ").append(orderDetail.getRequestedarrivaldate() != null ? df.format(orderDetail.getRequestedarrivaldate()) : "").append(HtmlString.BR);
                if (orderDetail.getReceiveddate() != null)
                {
                    msgHtml.unsafeAppend("RECEIVED BY: ").append(Objects.toString(orderDetail.getReceivedby(), ""))
                            .unsafeAppend("RECEIVED DATE: ").append(df.format(orderDetail.getReceiveddate())).append(HtmlString.BR);
                }
                if (orderDetail.getDatecancelled() != null)
                    msgHtml.unsafeAppend("DATE CANCELLED: ").append(df.format(orderDetail.getDatecancelled())).append(HtmlString.BR);
                msgHtml.append(HtmlString.BR);
            }
            msgHtml.unsafeAppend("Please check the ")
                    .append(DOM.createHtml(A(at(href, url.getURIString()), "purchase order")))
                    .unsafeAppend(" for more details!<br/><br/>THANK YOU!");

            try
            {
                MailHelper.MultipartMessage message = MailHelper.createMultipartMessage();
                message.setSubject(subject);
                message.setContent(msgHtml.toString(), MimeType.HTML.getContentType());
                message.setFrom(LookAndFeelProperties.getInstance(getContainer()).getSystemEmailAddress());

                if (requestUser != null)
                {
                    message.setRecipients(Message.RecipientType.TO, requestUser.getEmail());
                    MailHelper.send(message, getUser(), getContainer());
                }

                for (User slaAdminUser : slaAdminUsers)
                {
                    message.setRecipients(Message.RecipientType.TO, slaAdminUser.getEmail());
                    MailHelper.send(message, getUser(), getContainer());
                }
            }
            catch (MessagingException | ConfigurationException e)
            {
                errors.reject(ERROR_MSG, "Error: " + e.getMessage());
            }

            response.put("success", true);
            return response;
        }

        private String getOrderDetailStatus(PurchaseForm order, PurchaseDetails details)
        {
            // Email notifications sent:
            // 1. Order submitted – If ("ConfirmationNum is NULL") - DEFAULT
            // 2. Order placed with vendor – If ("ConfirmationNum is not NULL" AND "OrderDate is not NULL)
            // 3. Order received – If ("ReceivedDate is not NULL" AND "Receivedby is not NULL") AND ("OrderDate is not NULL") AND ("DateCancelled is NULL" AND "Cancelledby is null")
            // 4. Order canceled – If ("DateCancelled is not NULL" AND "Cancelledby is not null")
            if (details.getDatecancelled() != null && details.getCancelledby() != null)
            {
                return "CANCELLED";
            }
            else if (order.getOrderdate() != null && details.getReceiveddate() != null && details.getReceivedby() != null
                    && details.getCancelledby() == null && details.getDatecancelled() == null)
            {
                return "RECEIVED";
            }
            else if (order.getConfirmationnum() != null && order.getOrderdate() != null)
            {
                return "PLACED WITH VENDOR";
            }

            return "SUBMITTED";
        }
    }

    public static class PurchaseOrderEmailForm
    {
        private int _rowId;
        private String _objectId;
        private String _action = "SUBMITTED";

        public void setRowId(int rowId)
        {
            _rowId = rowId;
        }

        public int getRowId()
        {
            return _rowId;
        }

        public void setObjectId(String objectId)
        {
            _objectId = objectId;
        }

        public String getObjectId()
        {
            return _objectId;
        }

        public void setAction(String action)
        {
            _action = action;
        }

        public String getAction()
        {
            return _action;
        }
    }

    @RequiresPermission(InsertPermission.class)
    public static class InsertPurchaseOrderAction extends MutatingApiAction<PurchaseForm>
    {
        private Container _adminContainer;

        @Override
        public void validateForm(PurchaseForm form, Errors errors)
        {
            _adminContainer = SLAManager.get().getAdminContainer(getContainer());
            if (_adminContainer == null)
                errors.reject(ERROR_MSG, "No SLAPurchaseOrderAdminContainer module property configured.");

            if (form.getPurchaseDetails().isEmpty())
                errors.reject(ERROR_MSG, "No purchaseDetails records provided.");
        }

        @Override
        public Object execute(PurchaseForm form, BindException errors) throws Exception
        {
            ApiSimpleResponse response = new ApiSimpleResponse();

            // set the records containerId values to the adminContainer
            form.setContainerid(_adminContainer.getEntityId());
            for (PurchaseDetails purchaseDetail : form.getPurchaseDetails())
                purchaseDetail.setContainerid(_adminContainer.getEntityId());

            try (DbScope.Transaction transaction = SLASchema.getInstance().getSchema().getScope().ensureTransaction())
            {
                PurchaseForm order = SLAManager.get().insertPurchaseOrder(getUser(), form);
                response.put("rowid", order.getRowid());
                response.put("objectid", order.getObjectid());
                transaction.commit();
            }
            catch (Exception e)
            {
                errors.reject(ERROR_MSG, "Error creating purchase order: " + e.getMessage());
            }

            response.put("success", true);
            return response;
        }
    }

    @RequiresPermission(ReadPermission.class)
    public static class GetPurchaseOrderDraftAction extends ReadOnlyApiAction<PurchaseDraftForm>
    {
        private Container _adminContainer;
        private PurchaseDraftForm _draft;

        @Override
        public void validateForm(PurchaseDraftForm form, Errors errors)
        {
            _adminContainer = SLAManager.get().getAdminContainer(getContainer());
            if (_adminContainer == null)
                errors.reject(ERROR_MSG, "No SLAPurchaseOrderAdminContainer module property configured.");

            if (form.getRowid() == null)
                errors.reject(ERROR_MSG, "No purchase draft rowid provided.");

            _draft = SLAManager.get().getPurchaseOrderDraft(getContainer(), form.getRowid());
            if (_draft == null)
                errors.reject(ERROR_MSG, "No purchase draft found for rowid: " + form.getRowid());
            else if (!getUser().hasRootAdminPermission() && _draft.getOwner() != getUser().getUserId())
                errors.reject(ERROR_MSG, "You do not have permissions to view the purchase draft for rowid: " + form.getRowid());
        }

        @Override
        public ApiResponse execute(PurchaseDraftForm form, BindException errors) throws Exception
        {
            ApiSimpleResponse response = new ApiSimpleResponse();
            response.put("rowid", _draft.getRowid());
            response.put("owner", _draft.getOwner());
            response.put("content", _draft.getContent());
            response.put("success", true);
            return response;
        }
    }

    @RequiresPermission(InsertPermission.class)
    public static class SavePurchaseOrderDraftAction extends MutatingApiAction<PurchaseDraftForm>
    {
        private Container _adminContainer;

        @Override
        public void validateForm(PurchaseDraftForm form, Errors errors)
        {
            _adminContainer = SLAManager.get().getAdminContainer(getContainer());
            if (_adminContainer == null)
                errors.reject(ERROR_MSG, "No SLAPurchaseOrderAdminContainer module property configured.");

            // validate that required fields are provided
            if (form.isToBeDeleted() && form.getRowid() == null)
                errors.reject(ERROR_MSG, "No rowid provided for delete purchase draft.");
            if (!form.isToBeDeleted() && (form.getOwner() == null || form.getContent() == null))
                errors.reject(ERROR_MSG, "Owner and Content values required for purchase draft.");

            // if this is an update, validate that the user is allowed to update this draft (i.e. admin or owner)
            if (form.getRowid() != null)
            {
                PurchaseDraftForm existingDraft = SLAManager.get().getPurchaseOrderDraft(getContainer(), form.getRowid());
                if (existingDraft == null)
                    errors.reject(ERROR_MSG, "No purchase draft found for rowid: " + form.getRowid());
                else if (!getUser().hasRootAdminPermission() && existingDraft.getOwner() != getUser().getUserId())
                    errors.reject(ERROR_MSG, "You do not have permissions to update the purchase draft for rowid: " + form.getRowid());
            }
        }

        @Override
        public Object execute(PurchaseDraftForm form, BindException errors) throws Exception
        {
            ApiSimpleResponse response = new ApiSimpleResponse();

            // set the records containerId values to the adminContainer
            form.setContainerid(_adminContainer.getEntityId());

            try (DbScope.Transaction transaction = SLASchema.getInstance().getSchema().getScope().ensureTransaction())
            {
                if (form.isToBeDeleted())
                {
                    int numDeleted = SLAManager.get().deletePurchaseOrderDraft(getContainer(), form.getRowid());
                    response.put("deletedRowid", form.getRowid());
                }
                else
                {
                    PurchaseDraftForm draft = SLAManager.get().savePurchaseOrderDraft(getUser(), form);
                    response.put("rowid", draft.getRowid());
                }

                transaction.commit();
            }
            catch (Exception e)
            {
                errors.reject(ERROR_MSG, "Error saving purchase order draft: " + e.getMessage());
            }

            response.put("success", true);
            return response;
        }
    }
}