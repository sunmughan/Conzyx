package com.codeair.mhe.factory.generators

import com.codeair.mhe.factory.model.AppBlueprint
import com.codeair.mhe.factory.model.AppFramework
import java.io.File

/**
 * Generates production-ready, typed API clients for Kotlin (Retrofit), Flutter (Dio), or React Native (Axios).
 */
object ApiIntegrationGenerator {

    fun generateApiClientBundle(targetDir: File, blueprint: AppBlueprint): List<File> {
        val createdFiles = mutableListOf<File>()
        val apiDir = File(targetDir, "api_client").apply { mkdirs() }

        when (blueprint.framework) {
            AppFramework.ANDROID_COMPOSE -> {
                createdFiles += writeFile(apiDir, "ApiClient.kt", generateKotlinRetrofitClient(blueprint))
                createdFiles += writeFile(apiDir, "NetworkResult.kt", generateKotlinNetworkResult(blueprint))
            }
            AppFramework.FLUTTER -> {
                createdFiles += writeFile(apiDir, "api_client.dart", generateFlutterDioClient(blueprint))
            }
            AppFramework.REACT_NATIVE -> {
                createdFiles += writeFile(apiDir, "apiClient.ts", generateReactNativeAxiosClient(blueprint))
            }
            AppFramework.FULLSTACK_BACKEND -> {
                // Generate OpenAPI spec
                createdFiles += writeFile(apiDir, "openapi.json", generateOpenApiSpec(blueprint))
            }
        }

        return createdFiles
    }

    private fun generateKotlinRetrofitClient(blueprint: AppBlueprint): String {
        val host = blueprint.backendHost.trim()
        // No placeholder host is ever emitted: with a real backend host
        // the client uses it; without one, the caller must pass the real
        // host to create(), so the generated app cannot silently call a
        // host that does not exist.
        return if (host.isNotBlank()) {
            """
            package ${blueprint.packageName}.data.remote

            import okhttp3.OkHttpClient
            import okhttp3.logging.HttpLoggingInterceptor
            import retrofit2.Retrofit
            import retrofit2.converter.gson.GsonConverterFactory
            import java.util.concurrent.TimeUnit

            object ApiClient {
                private const val BASE_URL = "$host"

                private val okHttpClient: OkHttpClient by lazy {
                    OkHttpClient.Builder()
                        .connectTimeout(30, TimeUnit.SECONDS)
                        .readTimeout(30, TimeUnit.SECONDS)
                        .writeTimeout(30, TimeUnit.SECONDS)
                        .addInterceptor(HttpLoggingInterceptor().apply {
                            level = HttpLoggingInterceptor.Level.BODY
                        })
                        .build()
                }

                val retrofit: Retrofit by lazy {
                    Retrofit.Builder()
                        .baseUrl(BASE_URL)
                        .client(okHttpClient)
                        .addConverterFactory(GsonConverterFactory.create())
                        .build()
                }

                val service: ApiService by lazy {
                    retrofit.create(ApiService::class.java)
                }
            }
        """.trimIndent()
        } else {
            """
            package ${blueprint.packageName}.data.remote

            import okhttp3.OkHttpClient
            import okhttp3.logging.HttpLoggingInterceptor
            import retrofit2.Retrofit
            import retrofit2.converter.gson.GsonConverterFactory
            import java.util.concurrent.TimeUnit

            object ApiClient {
                // No backend host was supplied when this client was
                // generated, so there is no default host. Pass the real
                // backend URL to create() instead of editing in a
                // placeholder.
                fun create(baseUrl: String): ApiService {
                    val okHttpClient = OkHttpClient.Builder()
                        .connectTimeout(30, TimeUnit.SECONDS)
                        .readTimeout(30, TimeUnit.SECONDS)
                        .writeTimeout(30, TimeUnit.SECONDS)
                        .addInterceptor(HttpLoggingInterceptor().apply {
                            level = HttpLoggingInterceptor.Level.BODY
                        })
                        .build()
                    return Retrofit.Builder()
                        .baseUrl(baseUrl)
                        .client(okHttpClient)
                        .addConverterFactory(GsonConverterFactory.create())
                        .build()
                        .create(ApiService::class.java)
                }
            }
        """.trimIndent()
        }
    }

    private fun generateKotlinNetworkResult(blueprint: AppBlueprint): String = """
        package ${blueprint.packageName}.data.remote

        sealed class NetworkResult<out T> {
            data class Success<out T>(val data: T) : NetworkResult<T>()
            data class Error(val code: Int, val message: String) : NetworkResult<Nothing>()
            data class Exception(val throwable: Throwable) : NetworkResult<Nothing>()
            object Loading : NetworkResult<Nothing>()
        }
    """.trimIndent()

    private fun generateFlutterDioClient(blueprint: AppBlueprint): String {
        val host = blueprint.backendHost.trim()
        // No placeholder host is ever emitted: with a real backend host
        // the client uses it; without one, the caller must pass the real
        // host to the factory.
        return if (host.isNotBlank()) {
            """
        import 'package:dio/dio.dart';

        class MobileApiClient {
          static final MobileApiClient _instance = MobileApiClient._internal();
          factory MobileApiClient() => _instance;

          late final Dio dio;

          MobileApiClient._internal() {
            dio = Dio(
              BaseOptions(
                baseUrl: '$host',
                connectTimeout: const Duration(seconds: 20),
                receiveTimeout: const Duration(seconds: 20),
                headers: {
                  'Content-Type': 'application/json',
                  'Accept': 'application/json',
                },
              ),
            );

            dio.interceptors.add(
              LogInterceptor(requestBody: true, responseBody: true),
            );
          }
        }
    """.trimIndent()
        } else {
            """
        import 'package:dio/dio.dart';

        class MobileApiClient {
          static MobileApiClient? _instance;
          // No backend host was supplied when this client was generated,
          // so there is no default host. Pass the real backend URL here.
          factory MobileApiClient({required String baseUrl}) =>
              _instance ??= MobileApiClient._internal(baseUrl: baseUrl);

          late final Dio dio;

          MobileApiClient._internal({required String baseUrl}) {
            dio = Dio(
              BaseOptions(
                baseUrl: baseUrl,
                connectTimeout: const Duration(seconds: 20),
                receiveTimeout: const Duration(seconds: 20),
                headers: {
                  'Content-Type': 'application/json',
                  'Accept': 'application/json',
                },
              ),
            );

            dio.interceptors.add(
              LogInterceptor(requestBody: true, responseBody: true),
            );
          }
        }
    """.trimIndent()
        }
    }

    private fun generateReactNativeAxiosClient(blueprint: AppBlueprint): String {
        val host = blueprint.backendHost.trim()
        // No placeholder host is ever emitted: with a real backend host
        // the client uses it; without one, the caller must pass the real
        // host to createApi().
        return if (host.isNotBlank()) {
            """
        import axios from 'axios';

        export const api = axios.create({
          baseURL: '$host',
          timeout: 20000,
          headers: {
            'Content-Type': 'application/json',
          },
        });

        api.interceptors.request.use((config) => {
          // Injected auth tokens or telemetry headers
          return config;
        });

        api.interceptors.response.use(
          (response) => response,
          (error) => {
            console.error('API Error:', error?.response?.data || error.message);
            return Promise.reject(error);
          }
        );
    """.trimIndent()
        } else {
            """
        import axios from 'axios';

        // No backend host was supplied when this client was generated, so
        // there is no default host. Pass the real backend URL to
        // createApi() instead of editing in a placeholder.
        export const createApi = (baseURL: string) => {
          const api = axios.create({
            baseURL,
            timeout: 20000,
            headers: {
              'Content-Type': 'application/json',
            },
          });

          api.interceptors.request.use((config) => {
            // Injected auth tokens or telemetry headers
            return config;
          });

          api.interceptors.response.use(
            (response) => response,
            (error) => {
              console.error('API Error:', error?.response?.data || error.message);
              return Promise.reject(error);
            }
          );

          return api;
        };
    """.trimIndent()
        }
    }

    private fun generateOpenApiSpec(blueprint: AppBlueprint): String {
        return """
            {
              "openapi": "3.0.0",
              "info": {
                "title": "${blueprint.name} API",
                "version": "${blueprint.buildConfig.versionName}",
                "description": "${blueprint.description}"
              },
              "paths": {
                ${blueprint.endpoints.joinToString(",\n    ") { ep ->
                    "\"${ep.path}\": { \"${ep.method.lowercase()}\": { \"summary\": \"${ep.summary}\" } }"
                }}
              }
            }
        """.trimIndent()
    }

    private fun writeFile(dir: File, name: String, content: String): File {
        val file = File(dir, name)
        file.parentFile?.mkdirs()
        file.writeText(content.trimIndent())
        return file
    }
}
