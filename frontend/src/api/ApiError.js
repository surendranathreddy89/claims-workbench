/**
 * Error thrown for every failed backend call.
 * status:  HTTP status (0 when the server could not be reached)
 * problem: the RFC 9457 ProblemDetail body ({ title, status, detail, ...extra fields })
 */
export class ApiError extends Error {
  constructor(status, problem) {
    super(problem?.detail || problem?.title || `Request failed with status ${status}`);
    this.name = 'ApiError';
    this.status = status;
    this.problem = problem ?? {};
  }

  get isNotFound() {
    return this.status === 404;
  }

  /** 4xx: retrying the same request will not help. */
  get isClientError() {
    return this.status >= 400 && this.status < 500;
  }
}
