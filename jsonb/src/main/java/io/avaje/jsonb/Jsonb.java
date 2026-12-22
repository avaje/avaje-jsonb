package io.avaje.jsonb;

import java.io.InputStream;
import java.io.OutputStream;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.file.Path;
import java.util.function.Supplier;

import io.avaje.json.JsonAdapter;
import io.avaje.json.JsonReader;
import io.avaje.json.JsonWriter;
import io.avaje.json.PropertyNames;
import io.avaje.json.stream.BufferRecycleStrategy;
import io.avaje.json.stream.JsonOutput;
import io.avaje.json.stream.JsonStream;
import io.avaje.jsonb.core.DefaultBootstrap;
import io.avaje.jsonb.spi.JsonStreamFactory;
import io.avaje.jsonb.spi.JsonbComponent;

/**
 * Provides access to json adapters by type.
 *
 * <h4>Initialise with defaults</h3>
 *
 * <pre>{@code
 *   Jsonb jsonb = Jsonb.builder().build();
 * }</pre>
 *
 * <h4>Initialise with some configuration</h3>
 *
 * <pre>{@code
 *   Jsonb jsonb = Jsonb.builder()
 *     .serializeNulls(true)
 *     .serializeEmpty(true)
 *     .failOnUnknown(true)
 *     .build();
 * }</pre>
 *
 * <h4>Initialise using Jackson core with configuration</h3>
 * <p>
 * We need to include the dependency <code>io.avaje:avaje-jsonb-jackson</code> to do this.
 * This will use Jackson core JsonParser and JsonGenerator to do the underlying parsing and generation.
 * </p>
 * <pre>{@code
 *
 *   // create the Jackson JsonFactory
 *   JsonFactory customFactory = ...;
 *
 *   var jacksonAdapter = JacksonAdapter.builder()
 *     .serializeNulls(true)
 *     .jsonFactory(customFactory)
 *     .build();
 *
 *   Jsonb jsonb = Jsonb.builder()
 *     .adapter(jacksonAdapter)
 *     .build();
 *
 * }</pre>
 *
 * <h4>fromJson</h4>
 * <p>
 * Read json content from: String, byte[], Reader, InputStream, JsonReader
 * </p>
 * <pre>{@code
 *
 *  JsonType<Customer> customerType = jsonb.type(Customer.class);
 *
 *  Customer customer = customerType.fromJson(content);
 *
 * }</pre>
 *
 * <h4>toJson</h4>
 * <p>
 * Write json content to: String, byte[], Writer, OutputStream, JsonWriter
 * </p>
 * <pre>{@code
 *
 *  JsonType<Customer> customerType = jsonb.type(Customer.class);
 *
 *  String asJson = customerType.toJson(customer);
 *
 * }</pre>
 */
public interface Jsonb {

  /**
   * Create a new Jsonb.Builder to configure and build the Jsonb instance.
   * <p>
   * We can register JsonAdapter's to use for specific types before building and returning
   * the Jsonb instance to use.
   * <p>
   * Note that JsonAdapter's that are generated are automatically registered via service
   * loading so there is no need to explicitly register those generated JsonAdapters.
   *
   * <pre>{@code
   *
   *   Jsonb jsonb = Jsonb.builder()
   *     .serializeNulls(true)
   *     .serializeEmpty(true)
   *     .failOnUnknown(true)
   *     .build();
   *
   * }</pre>
   */
  static Builder builder() {
    return DefaultBootstrap.builder();
  }

  /**
   * Get the default Jsonb instance with all generated adapters configured.
   *
   * <p>This is a faster alternative to {@code Jsonb.builder().build()} that will return the same
   * singleton instance.
   */
  static Jsonb instance() {
    return DefaultBootstrap.defaultInstance();
  }

  /**
   * Return json content for the given object.
   * <p>
   * This is a convenience method for {@code jsonb.type(Object.class).toJson(any) }
   *
   * @param any The object to return as json string
   * @return Return json content for the given object.
   */
  String toJson(Object any);

  /**
   * Return json content in pretty format for the given object.
   * <p>
   * This is a convenience method for {@code jsonb.type(Object.class).toJsonPretty(any) }
   *
   * @param any The object to return as json string in pretty format
   * @return Return json content in pretty format for the given object.
   */
  String toJsonPretty(Object any);

  /**
   * Return the value as json content in bytes form.
   * <p>
   * This is a convenience method for {@code jsonb.type(Object.class).toJsonBytes(any) }
   */
  byte[] toJsonBytes(Object any);

  /**
   * Write to the given writer.
   * <p>
   * This is a convenience method for {@code jsonb.type(Object.class).toJson(any, writer) }
   */
  void toJson(Object any, Writer writer);

  /**
   * Write to the given outputStream.
   * <p>
   * This is a convenience method for {@code jsonb.type(Object.class).toJsonBytes(any, outputStream) }
   */
  void toJson(Object any, OutputStream outputStream);

  /**
   * Write to the given path.
   * <p>
   * This is a convenience method for {@code jsonb.type(Object.class).toJson(any, path) }
   */
  default void toJson(Object any, Path path) {
    type(Object.class).toJson(any, path);
  }

  /**
   * Write to the given writer.
   * <p>
   * This is a convenience method for {@code jsonb.type(Object.class).toJson(any, writer) }
   */
  void toJson(Object any, JsonWriter jsonWriter);

  /**
   * Write to the given jsonOutput.
   * <p>
   * This is a convenience method for {@code jsonb.type(Object.class).toJson(any, jsonOutput) }
   */
  void toJson(Object any, JsonOutput jsonOutput);

  /**
   * Return the JsonType used to read and write json for the given class.
   *
   * <h3>fromJson() example</h3>
   * <pre>{@code
   *
   *   Customer customer = jsonb
   *     .type(Customer.class)
   *     .fromJson(jsonContent);
   *
   *
   *   // list
   *   List<Customer> customers = jsonb
   *     .type(Customer.class)
   *     .list()
   *     .fromJson(jsonContent);
   *
   * }</pre>
   *
   * <h3>toJson() example</h3>
   * <pre>{@code
   *
   *   Object anything = ...
   *   String jsonContent = jsonb.toJson(anything);
   *
   *   Customer customer = ...
   *
   *   // any type toJson()
   *   String jsonContent = jsonb.toJson(customer);
   *
   *   // or use .type(Customer.class) if we like
   *   String jsonContent = jsonb
   *     .type(Customer.class)
   *     .toJson(customer);
   *
   * }</pre>
   *
   * <h3>Using Object.class</h3>
   * <p>
   * We can use <code>type(Object.class)</code> when we don't know the specific type that is being
   * written toJson or read fromJson.
   * <p>
   *
   * <h3>Object toJson()</h3>
   * <pre>{@code
   *
   *   Object any = ...
   *
   *   String jsonContent = jsonb
   *     .type(Object.class)
   *     .toJson(any);
   *
   *   // which is the same as
   *   String jsonContent = jsonb.toJson(any);
   *
   * }</pre>
   * <p>
   * When using <code>Object.class</code> and writing <code>toJson()</code> then the underlying JsonAdapter
   * is determined dynamically based on the type of the object value passed in.
   * <p>
   * When using <code>Object.class</code> and reading <code>fromJson()</code> then the java types used in
   * the result are determined dynamically based on the json types being read and the resulting java types
   * are ArrayList, LinkedHashMap, String, boolean, and double.
   *
   * @throws IllegalStateException if an adapter cannot be found
   */
  <T> JsonType<T> type(Class<T> cls);

  /**
   * Return the JsonType used to read and write json for the given type.
   * <p>
   * We can use {@link Types} to obtain common generic types for List, Set, Map, Array etc.
   *
   * <h3>Example</h3>
   * <pre>{@code
   *
   *   JsonType<List<String>> listOfStringType = jsonb.type(Types.listOf(String.class))
   *
   *   JsonType<List<Customer>> listOfCustomerType = jsonb.type(Types.listOf(Customer.class))
   *
   *   JsonType<Map<String,Integer>> adapter = jsonb.type(Types.mapOf(Integer.class))
   *
   * }</pre>
   *
   * <h3>Using Object.class</h3>
   * <p>
   * We can use <code>type(Object.class)</code> when we don't know the specific type that is being
   * written toJson or read fromJson.
   *
   * <h3>Object toJson()</h3>
   * <pre>{@code
   *
   *   Object any = ...
   *
   *   String jsonContent = jsonb
   *     .type(Object.class)
   *     .toJson(any);
   *
   *   // the same as
   *   String jsonContent = jsonb.toJson(any);
   *
   * }</pre>
   * <p>
   * When using <code>Object.class</code> and writing <code>toJson()</code> then the underlying JsonAdapter
   * is determined dynamically based on the type of the object value passed in.
   * <p>
   * When using <code>Object.class</code> and reading <code>fromJson()</code> then the java types used in
   * the result are determined dynamically based on the json types being read and the resulting java types
   * are ArrayList, LinkedHashMap, String, boolean, and double.
   *
   * @throws IllegalStateException if an adapter cannot be found
   */
  <T> JsonType<T> type(Type type);

  /**
   * Return the JsonType for the given value using the class of the value being passed in.
   * <p>
   * This is a helper method that supports returning an inferred generic type.
   *
   * @param value The value of the given type
   * @param <T>   The inferred generic parameter type
   * @return JsonType for the given value
   */
  <T> JsonType<T> typeOf(Object value);

  /**
   * Return the JsonReader used to read the given json content.
   */
  JsonReader reader(String json);

  /**
   * Return the JsonReader used to read the given json content in bytes.
   */
  JsonReader reader(byte[] jsonBytes);

  /**
   * Return the JsonReader used to read the json content from the given reader.
   */
  JsonReader reader(Reader reader);

  /**
   * Return the JsonReader used to read the json content from the given inputStream.
   */
  JsonReader reader(InputStream inputStream);

  /**
   * Return the JsonWriter used to write json to the given writer.
   */
  JsonWriter writer(Writer writer);

  /**
   * Return the JsonWriter used to write json to the given outputStream.
   */
  JsonWriter writer(OutputStream outputStream);

  /**
   * Return the JsonWriter used to write json to the given output.
   */
  JsonWriter writer(JsonOutput output);

  /**
   * Return the property names as PropertyNames.
   * <p>
   * Provides the option of optimising the writing of json for property names
   * by having them already escaped and encoded rather than as plain strings.
   */
  PropertyNames properties(String... names);

  /**
   * Return the JsonAdapter used to read and write json for the given class.
   *
   * <p>JsonAdapter is generally used by generated serialization code. Application code should use
   * {@link Jsonb#type(Class)} and {@link JsonType} instead.
   *
   * @throws IllegalStateException if an adapter cannot be found
   */
  <T> JsonAdapter<T> adapter(Class<T> cls);

  /**
   * Return the JsonAdapter used to read and write json for the given type.
   *
   * <p>JsonAdapter is generally used by generated serialization code. Application code should use
   * {@link Jsonb#type(Type)} and {@link JsonType} instead.
   *
   * @throws IllegalStateException if an adapter cannot be found
   */
  <T> JsonAdapter<T> adapter(Type type);

  /**
   * Return a registered non-global custom adapter
   *
   * <p>JsonAdapter is generally used by generated serialization code. Application code should use
   * {@link Jsonb#type(Type)} and {@link JsonType} instead.
   *
   * @param clazz the class of the custom adapter to retrieve
   * @return the custom adapter used to read and write json for the given type.
   */
  <T> JsonAdapter<T> customAdapter(Class<? extends JsonAdapter<?>> clazz);

  /**
   * Raw JsonAdapter for raw json content.
   */
  JsonAdapter<String> rawAdapter();

  /**
   * Check if a JsonAdapter exists for the given class.
   *
   * @param cls The class to check for adapter availability
   * @return true if an adapter exists, false otherwise
   */
  boolean hasAdapter(Class<?> cls);

  /**
   * Check if a JsonAdapter exists for the given type.
   *
   * @param type The type to check for adapter availability
   * @return true if an adapter exists, false otherwise
   */
  boolean hasAdapter(Type type);

  /**
   * Build the Jsonb instance adding JsonAdapter, Factory or AdapterBuilder.
   */
  interface Builder {

    /**
     * Set to serialise null values or not.
     * <p>
     * Default is to not serialise nulls.
     */
    Builder serializeNulls(boolean serializeNulls);

    /**
     * Set to serialise empty collections or not.
     * <p>
     * Default is to serialise empty collections.
     */
    Builder serializeEmpty(boolean serializeEmpty);

    /**
     * Set failOnUnknown to true such that an exception is thrown when unknown
     * properties are read in the json content.
     */
    Builder failOnUnknown(boolean failOnUnknown);

    /**
     * Set to true to fail on NULL for primitive types. Defaults to false, where
     * a NULL is allowed and returned as the default value of the primitive (false, 0).
     */
    Builder failOnNullPrimitives(boolean failOnNullPrimitives);

    /**
     * Set to true for BigDecimal and BigInteger to serialise as String values rather than number values.
     */
    Builder mathTypesAsString(boolean mathTypesAsString);

    /**
     * Set to true for Calendar to serialise as String with timezone and false to serialise
     * as UTC epoch millis. Defaults to false.
     */
    Builder calendarAsString(boolean calendarAsString);

    /**
     * Set to true to allow custom adapters for the direct scalar types ({@code String},
     * {@code boolean}/{@code Boolean}, {@code int}/{@code Integer}, {@code long}/{@code Long} and
     * {@code double}/{@code Double}). Defaults to false, where registering such an adapter fails
     * on {@link #build()}.
     *
     * <p>Only set this when the generated adapters are compiled with the annotation
     * processor option {@code -Ajsonb.directScalars=false}, so that they delegate to the
     * registered adapters.
     */
    Builder allowScalarAdapters(boolean allowScalarAdapters);

    /**
     * Determines how byte buffers are recycled
     */
    Builder bufferRecycling(BufferRecycleStrategy strategy);

    /**
     * Set to true to confirm property names when reading. Defaults to false.
     *
     * <p>By default property names are matched by their hash only, so a key that is not a property
     * name but shares the hash of a property name is read as that property. Set this to true when
     * json content is checked or filtered by key name before it is read (for example by a gateway),
     * such that a key is only read as a property when it equals the property name. Enabling this
     * has a 15-25% cost to read performance.
     */
    Builder strictPropertyNames(boolean strictPropertyNames);

    /**
     * Set the maximum number of digits in a numeric value.
     * Custom JsonStream implementations may ignore this setting.
     */
    default Builder parserMaxNumberDigits(int maxNumberDigits) {
      return this;
    }

    /**
     * Set the maximum decoded string buffer size.
     * Custom JsonStream implementations may ignore this setting.
     */
    default Builder parserMaxStringBuffer(int maxStringBuffer) {
      return this;
    }

    /**
     * Set the maximum buffer size used when reading raw JSON content.
     * Custom JsonStream implementations may ignore this setting.
     */
    default Builder parserMaxRawBuffer(int maxRawBuffer) {
      return this;
    }

    /**
     * Explicitly set the adapter to use.
     *
     * <p>When not set, the JsonStream is service loaded using {@link JsonStreamFactory} with a
     * fallback default of using the built-in implementation.
     *
     * @param streamAdapter The underlying adapter to use when generating and parsing
     */
    Builder adapter(JsonStream streamAdapter);

    /**
     * Add a JsonAdapter to use for the given type.
     *
     * <p>Adapters cannot be registered for {@code String}, {@code boolean}/{@code Boolean},
     * {@code int}/{@code Integer}, {@code long}/{@code Long}, or {@code double}/{@code Double}
     * unless {@link #allowScalarAdapters(boolean)} is set.
     */
    <T> Builder add(Type type, JsonAdapter<T> jsonAdapter);

    /**
     * Add a Supplier which provides a JsonAdapter to use for the given type.
     *
     * <p>Adapters cannot be registered for the direct scalar types documented on
     * {@link #add(Type, JsonAdapter)}.
     */
    <T> Builder add(Type type, Supplier<JsonAdapter<T>> builder);

    /**
     * Add a AdapterBuilder which provides a JsonAdapter to use for the given type.
     *
     * <p>Adapters cannot be registered for the direct scalar types documented on
     * {@link #add(Type, JsonAdapter)}.
     */
    Builder add(Type type, AdapterBuilder builder);

    /**
     * Add a Component which can provide multiple JsonAdapters and or configuration.
     */
    Builder add(JsonbComponent component);

    /**
     * Add a JsonAdapter.Factory which provides JsonAdapters to use.
     *
     * <p>A factory that returns an adapter for one of the direct scalar types documented on
     * {@link #add(Type, JsonAdapter)} will fail when that adapter is requested.
     */
    Builder add(AdapterFactory factory);

    /**
     * Set the ClassLoader to use when loading modules.
     *
     * @param classLoader The ClassLoader to use
     */
    Builder classLoader(ClassLoader classLoader);

    /**
     * Build and return the Jsonb instance with all the given adapters and factories registered.
     */
    Jsonb build();
  }

  /**
   * Function to build a JsonAdapter that needs Jsonb.
   */
  @FunctionalInterface
  interface AdapterBuilder {

    /**
     * Create a JsonAdapter given the Jsonb instance.
     */
    JsonAdapter<?> build(Jsonb jsonb);
  }
}
