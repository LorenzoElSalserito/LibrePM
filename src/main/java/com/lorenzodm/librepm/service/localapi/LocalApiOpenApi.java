package com.lorenzodm.librepm.service.localapi;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.lorenzodm.librepm.api.controller.LocalApiController;
import com.lorenzodm.librepm.metamodel.generated.TaskSchema;
import com.lorenzodm.librepm.security.RequiresScope;
import com.lorenzodm.librepm.service.MetricRegistry;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.info.BuildProperties;
import org.springframework.context.annotation.Lazy;
import org.springframework.core.MethodParameter;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ValueConstants;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.time.LocalDate;
import java.util.*;

/**
 * The OpenAPI 3 document of the local API, built from its routes as they are mapped: every operation carries the
 * scopes its route declares ({@link RequiresScope}), and the work item schemas take their limits and values from the
 * metamodel's task type ({@link TaskSchema}). A route without a described answer fails the build of the document, so
 * the document cannot fall behind the routes.
 */
@Component
public class LocalApiOpenApi {

    /** What each route answers, by handler method: a schema name, an array of one ({@code Name[]}) or a file. */
    static final Map<String, String> ANSWERS = Map.ofEntries(
            Map.entry("me", "Me"),
            Map.entry("openApi", "OpenApiDocument"),
            Map.entry("projects", "Project[]"),
            Map.entry("project", "Project"),
            Map.entry("workItems", "WorkItem[]"),
            Map.entry("workItem", "WorkItem"),
            Map.entry("create", "WorkItem"),
            Map.entry("update", "WorkItem"),
            Map.entry("options", "WorkItemOptions"),
            Map.entry("metrics", "Metric[]"),
            Map.entry("report", "file"));

    private final RequestMappingHandlerMapping mappings;
    private final ObjectMapper json;

    @Autowired(required = false)
    private BuildProperties build;

    public LocalApiOpenApi(@Lazy @Qualifier("requestMappingHandlerMapping") RequestMappingHandlerMapping mappings, ObjectMapper json) {
        this.mappings = mappings;
        this.json = json;
    }

    public ObjectNode document(String baseUrl) {
        ObjectNode doc = json.createObjectNode();
        doc.put("openapi", "3.0.3");
        ObjectNode info = doc.putObject("info");
        info.put("title", "LibrePM local API");
        info.put("version", build != null ? build.getVersion() : "dev");
        info.put("description", "For programs on this computer. Every request needs Authorization: Bearer with a personal token "
                + "created in Settings › Local API, acts for the profile of the token within its scopes and within that "
                + "profile's permissions on each project, and counts towards the requests per minute of the token.");
        doc.putArray("servers").addObject().put("url", baseUrl);
        ObjectNode bearer = doc.putObject("components").putObject("securitySchemes").putObject("bearer");
        bearer.put("type", "http");
        bearer.put("scheme", "bearer");
        bearer.put("description", "A personal token, lpm_ followed by 43 characters.");
        schemas(((ObjectNode) doc.get("components")).putObject("schemas"));
        ObjectNode paths = doc.putObject("paths");

        List<Map.Entry<RequestMappingInfo, HandlerMethod>> routes = mappings.getHandlerMethods().entrySet().stream()
                .filter(e -> e.getValue().getBeanType() == LocalApiController.class)
                .sorted(Comparator.comparing(e -> e.getKey().getPatternValues().iterator().next()))
                .toList();
        for (var route : routes) {
            HandlerMethod handler = route.getValue();
            String path = route.getKey().getPatternValues().iterator().next();
            String relative = path.substring("/api/local/v1".length());
            ObjectNode item = paths.has(relative) ? (ObjectNode) paths.get(relative) : paths.putObject(relative);
            for (var method : route.getKey().getMethodsCondition().getMethods()) {
                item.set(method.name().toLowerCase(Locale.ROOT), operation(handler));
            }
        }
        return doc;
    }

    private ObjectNode operation(HandlerMethod handler) {
        String name = handler.getMethod().getName();
        String answer = ANSWERS.get(name);
        if (answer == null) throw new IllegalStateException("The local API route " + name + " has no described answer");
        RequiresScope required = handler.getMethodAnnotation(RequiresScope.class);
        List<String> scopes = required == null ? List.of() : Arrays.stream(required.value()).map(LocalApiScope::id).toList();

        ObjectNode op = json.createObjectNode();
        op.put("operationId", name);
        op.put("description", scopes.isEmpty() ? "Any valid token." : "Needs the scopes " + String.join(", ", scopes) + ".");
        op.putArray("security").addObject().set("bearer", json.valueToTree(scopes));
        op.set("x-librepm-scopes", json.valueToTree(scopes));
        ArrayNode parameters = json.createArrayNode();
        for (MethodParameter parameter : handler.getMethodParameters()) {
            PathVariable path = parameter.getParameterAnnotation(PathVariable.class);
            RequestParam query = parameter.getParameterAnnotation(RequestParam.class);
            RequestHeader header = parameter.getParameterAnnotation(RequestHeader.class);
            if (path != null) parameters.add(parameter(parameterName(path.value(), parameter), "path", true, parameter));
            if (query != null) parameters.add(parameter(parameterName(query.value(), parameter), "query",
                    query.required() && ValueConstants.DEFAULT_NONE.equals(query.defaultValue()), parameter));
            if (header != null) parameters.add(parameter(header.value(), "header", header.required(), parameter));
            if (parameter.hasParameterAnnotation(RequestBody.class)) {
                ObjectNode body = op.putObject("requestBody");
                body.put("required", true);
                body.putObject("content").putObject("application/json").putObject("schema")
                        .put("$ref", "#/components/schemas/" + ("create".equals(name) ? "WorkItemCreate" : "WorkItemChange"));
            }
        }
        if (!parameters.isEmpty()) op.set("parameters", parameters);

        ObjectNode responses = op.putObject("responses");
        ObjectNode ok = responses.putObject("create".equals(name) ? "201" : "200");
        ok.put("description", "Done");
        if ("file".equals(answer)) {
            ok.putObject("content").putObject("application/octet-stream").putObject("schema").put("type", "string").put("format", "binary");
        } else {
            ok.putObject("content").putObject("application/json").set("schema", reference(answer));
        }
        for (String[] error : new String[][] {
                {"400", "Fields not accepted or not valid"}, {"401", "No valid personal token"},
                {"403", "Missing scope, missing permission of the profile, or a program on another computer"},
                {"404", "Not found, or the local API is off"}, {"429", "Too many requests for this token: see Retry-After"}}) {
            ObjectNode r = responses.putObject(error[0]);
            r.put("description", error[1]);
            r.putObject("content").putObject("application/json").putObject("schema").put("$ref", "#/components/schemas/Error");
        }
        return op;
    }

    private ObjectNode parameter(String name, String in, boolean required, MethodParameter parameter) {
        ObjectNode p = json.createObjectNode();
        p.put("name", name);
        p.put("in", in);
        p.put("required", required);
        Class<?> type = parameter.getParameterType();
        ObjectNode schema = p.putObject("schema");
        if (type == boolean.class || type == Boolean.class) schema.put("type", "boolean");
        else if (type == LocalDate.class) schema.put("type", "string").put("format", "date");
        else schema.put("type", "string");
        return p;
    }

    private static String parameterName(String declared, MethodParameter parameter) {
        return declared == null || declared.isEmpty() ? parameter.getParameterName() : declared;
    }

    private ObjectNode reference(String answer) {
        ObjectNode schema = json.createObjectNode();
        if (answer.endsWith("[]")) {
            schema.put("type", "array");
            schema.putObject("items").put("$ref", "#/components/schemas/" + answer.substring(0, answer.length() - 2));
        } else {
            schema.put("$ref", "#/components/schemas/" + answer);
        }
        return schema;
    }

    /** The answers and bodies; work item fields take their limits and values from the metamodel's task type. */
    private void schemas(ObjectNode schemas) {
        ObjectNode me = object(schemas, "Me");
        property(me, "profileId", "string");
        property(me, "displayName", "string");
        property(me, "scopes", "array").putObject("items").put("type", "string")
                .set("enum", json.valueToTree(Arrays.stream(LocalApiScope.values()).map(LocalApiScope::id).toList()));

        ObjectNode project = object(schemas, "Project");
        property(project, "id", "string");
        property(project, "code", "string").put("nullable", true).put("description", "Register code, LPM-year-number");
        property(project, "name", "string");
        property(project, "description", "string").put("nullable", true);
        property(project, "status", "string").put("nullable", true);
        property(project, "archived", "boolean");
        property(project, "updatedAt", "string").put("format", "date-time");

        ObjectNode item = object(schemas, "WorkItem");
        item.put("description", "A task of a project (work item type " + TaskSchema.WORK_ITEM_TYPE + ").");
        property(item, "id", "string");
        property(item, "code", "string").put("nullable", true).put("description", "Register code of the project, a slash and the task number");
        property(item, "projectId", "string");
        typeProperty(item);
        title(item);
        description(item);
        property(item, "statusId", "string").put("nullable", true);
        property(item, "status", "string").put("nullable", true);
        property(item, "done", "boolean");
        property(item, "priorityId", "string").put("nullable", true);
        property(item, "priority", "string").put("nullable", true);
        property(item, "deadline", "string").put("format", "date").put("nullable", true);
        progress(item).put("nullable", true);
        property(item, "assignedToMe", "boolean");
        property(item, "archived", "boolean");
        property(item, "createdAt", "string").put("format", "date-time");
        property(item, "updatedAt", "string").put("format", "date-time");

        ObjectNode create = writable(object(schemas, "WorkItemCreate"));
        create.putArray("required").add("title");
        writable(object(schemas, "WorkItemChange")).put("description", "Only the fields sent change.");

        ObjectNode options = object(schemas, "WorkItemOptions");
        ObjectNode status = property(options, "statuses", "array").putObject("items");
        status.put("type", "object");
        ObjectNode statusFields = status.putObject("properties");
        statusFields.putObject("id").put("type", "string");
        statusFields.putObject("name").put("type", "string");
        statusFields.putObject("done").put("type", "boolean");
        ObjectNode priority = property(options, "priorities", "array").putObject("items");
        priority.put("type", "object");
        ObjectNode priorityFields = priority.putObject("properties");
        priorityFields.putObject("id").put("type", "string");
        priorityFields.putObject("name").put("type", "string");
        priorityFields.putObject("level").put("type", "integer");
        property(options, "types", "array").putObject("items").put("type", "string").set("enum", json.valueToTree(TaskSchema.TYPE_VALUES));

        ObjectNode metric = object(schemas, "Metric");
        metric.put("description", "One metric of the project: aggregates only, never a figure per person.");
        property(metric, "id", "string");
        property(metric, "unit", "string").set("enum", names(MetricRegistry.Unit.values()));
        property(metric, "better", "string").set("enum", names(MetricRegistry.Better.values()));
        property(metric, "value", "number").put("nullable", true);
        property(metric, "currency", "string").put("nullable", true);
        property(metric, "level", "string").put("nullable", true).set("enum", names(MetricRegistry.Level.values()));

        object(schemas, "OpenApiDocument").put("additionalProperties", true);

        ObjectNode error = object(schemas, "Error");
        property(error, "status", "integer");
        property(error, "error", "string").put("description", "A stable code, such as LOCAL_API_OFF or FORBIDDEN");
        property(error, "message", "string");
        property(error, "path", "string");
    }

    /** The fields a program writes, as {@link LocalApiController#WRITABLE} accepts them. */
    private ObjectNode writable(ObjectNode schema) {
        schema.put("additionalProperties", false);
        title(schema);
        description(schema);
        typeProperty(schema);
        property(schema, "statusId", "string");
        property(schema, "priorityId", "string");
        property(schema, "deadline", "string").put("format", "date");
        progress(schema);
        return schema;
    }

    private void title(ObjectNode schema) {
        property(schema, "title", "string").put("minLength", 1).put("maxLength", TaskSchema.TITLE_MAX_LENGTH);
    }

    private void description(ObjectNode schema) {
        property(schema, "description", "string").put("maxLength", TaskSchema.DESCRIPTION_MAX_LENGTH).put("nullable", true);
    }

    private void typeProperty(ObjectNode schema) {
        property(schema, "type", "string").set("enum", json.valueToTree(TaskSchema.TYPE_VALUES));
    }

    private ObjectNode progress(ObjectNode schema) {
        return property(schema, "progress", "integer").put("minimum", 0).put("maximum", 100);
    }

    private JsonNode names(Enum<?>[] values) {
        return json.valueToTree(Arrays.stream(values).map(Enum::name).toList());
    }

    private ObjectNode object(ObjectNode schemas, String name) {
        ObjectNode schema = schemas.putObject(name);
        schema.put("type", "object");
        schema.putObject("properties");
        return schema;
    }

    private ObjectNode property(ObjectNode schema, String name, String type) {
        ObjectNode property = ((ObjectNode) schema.get("properties")).putObject(name);
        property.put("type", type);
        return property;
    }
}
