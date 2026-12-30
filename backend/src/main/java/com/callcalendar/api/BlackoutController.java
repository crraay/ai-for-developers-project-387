package com.callcalendar.api;

import com.callcalendar.service.BlackoutService;
import io.micronaut.core.annotation.Nullable;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.annotation.Body;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Delete;
import io.micronaut.http.annotation.Get;
import io.micronaut.http.annotation.PathVariable;
import io.micronaut.http.annotation.Post;
import io.micronaut.http.annotation.Put;
import io.micronaut.json.JsonMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;

/**
 * Host-managed blackout periods. Bounds are host-local wall-clock values interpreted in {@code
 * host_settings.timezone}; persisted rows are UTC instants.
 */
@Tag(name = "host-blackouts")
@Controller("/api/host/blackouts")
public class BlackoutController {

  private final BlackoutService service;
  private final JsonMapper jsonMapper;

  public BlackoutController(BlackoutService service, JsonMapper jsonMapper) {
    this.service = service;
    this.jsonMapper = jsonMapper;
  }

  @Get
  @Operation(summary = "List blackout periods", operationId = "listBlackouts")
  @ApiResponse(
      responseCode = "200",
      description = "Every blackout, ordered by UTC start ascending then id ascending",
      content =
          @Content(array = @ArraySchema(schema = @Schema(implementation = BlackoutResponse.class))))
  @ApiResponse(
      responseCode = "500",
      description = "Host timezone configuration is missing or invalid",
      content =
          @Content(
              mediaType = "application/problem+json",
              schema = @Schema(implementation = ProblemDetail.class)))
  public List<BlackoutResponse> list() {
    return service.list();
  }

  @Post
  @Operation(summary = "Create a blackout period", operationId = "createBlackout")
  @ApiResponse(
      responseCode = "201",
      description = "The created blackout, bounded in the current host timezone",
      content = @Content(schema = @Schema(implementation = BlackoutResponse.class)))
  @ApiResponse(
      responseCode = "400",
      description = "Missing, blank, malformed, out-of-range, or non-local blackout bounds",
      content =
          @Content(
              mediaType = "application/problem+json",
              schema = @Schema(implementation = ProblemDetail.class)))
  @ApiResponse(
      responseCode = "409",
      description = "Blackout overlaps an active booking; nothing was saved",
      content =
          @Content(
              mediaType = "application/problem+json",
              schema = @Schema(implementation = ProblemDetail.class)))
  @ApiResponse(
      responseCode = "500",
      description = "Host timezone configuration is missing or invalid",
      content =
          @Content(
              mediaType = "application/problem+json",
              schema = @Schema(implementation = ProblemDetail.class)))
  public HttpResponse<BlackoutResponse> create(@Body @Nullable byte[] rawBody) {
    BlackoutRequest request = BlackoutRequest.parse(jsonMapper, rawBody);
    return HttpResponse.created(service.create(request.start(), request.end()));
  }

  @Put("/{id}")
  @Operation(summary = "Update a blackout period", operationId = "updateBlackout")
  @ApiResponse(
      responseCode = "200",
      description = "The updated blackout, bounded in the current host timezone",
      content = @Content(schema = @Schema(implementation = BlackoutResponse.class)))
  @ApiResponse(
      responseCode = "400",
      description = "Missing, blank, malformed, out-of-range, or non-local blackout bounds",
      content =
          @Content(
              mediaType = "application/problem+json",
              schema = @Schema(implementation = ProblemDetail.class)))
  @ApiResponse(
      responseCode = "404",
      description = "No blackout with this id",
      content =
          @Content(
              mediaType = "application/problem+json",
              schema = @Schema(implementation = ProblemDetail.class)))
  @ApiResponse(
      responseCode = "409",
      description = "Blackout overlaps an active booking; nothing was saved",
      content =
          @Content(
              mediaType = "application/problem+json",
              schema = @Schema(implementation = ProblemDetail.class)))
  @ApiResponse(
      responseCode = "500",
      description = "Host timezone configuration is missing or invalid",
      content =
          @Content(
              mediaType = "application/problem+json",
              schema = @Schema(implementation = ProblemDetail.class)))
  public BlackoutResponse update(@PathVariable long id, @Body @Nullable byte[] rawBody) {
    BlackoutRequest request = BlackoutRequest.parse(jsonMapper, rawBody);
    return service.update(id, request.start(), request.end());
  }

  @Delete("/{id}")
  @Operation(summary = "Delete a blackout period", operationId = "deleteBlackout")
  @ApiResponse(responseCode = "204", description = "Blackout deleted")
  @ApiResponse(
      responseCode = "404",
      description = "No blackout with this id",
      content =
          @Content(
              mediaType = "application/problem+json",
              schema = @Schema(implementation = ProblemDetail.class)))
  public HttpResponse<?> delete(@PathVariable long id) {
    service.delete(id);
    return HttpResponse.noContent();
  }
}
