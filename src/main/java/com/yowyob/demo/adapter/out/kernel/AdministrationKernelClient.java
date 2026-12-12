package com.yowyob.demo.adapter.out.kernel;

import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import com.yowyob.demo.adapter.in.web.KernelApiException;

@Component
public class AdministrationKernelClient {
  private static final String TARGET = "Kernel /api/administration";
  private final String basePath;
  private final RestClient kernelRestClient;

  public AdministrationKernelClient(RestClient kernelRestClient) {
    this.kernelRestClient = kernelRestClient;
    this.basePath = "/api/administration";
  }

  public String get(String path) {
    try {
      return kernelRestClient.get().uri(resolve(path)).retrieve().body(String.class);
    } catch (RestClientResponseException error) {
      throw failure(error);
    } catch (ResourceAccessException error) {
      throw new KernelApiException(504, TARGET + " n'a pas répondu à temps", error);
    }
  }

  public String post(String path, Object body) {
    try {
      return kernelRestClient.post().uri(resolve(path)).body(body).retrieve().body(String.class);
    } catch (RestClientResponseException error) {
      throw failure(error);
    } catch (ResourceAccessException error) {
      throw new KernelApiException(504, TARGET + " n'a pas répondu à temps", error);
    }
  }

  private KernelApiException failure(RestClientResponseException error) {
    return new KernelApiException(error.getStatusCode().value(),
        TARGET + " a répondu " + error.getStatusCode().value(), error);
  }

  /**
   * Chemin relatif au préfixe du service (`/items`), ou chemin complet du noyau tel qu'il figure
   * dans API_USAGE.md (`/api/...`).
   */
  private String resolve(String path) {
    if (basePath.isBlank()) {
      throw new KernelApiException(503, TARGET + " : adresse non configurée");
    }
    if (path == null || path.isBlank() || "/".equals(path)) return basePath;
    if (path.startsWith("/api/") && !basePath.startsWith("http")) return path;
    return basePath + (path.startsWith("/") ? path : "/" + path);
  }
}
