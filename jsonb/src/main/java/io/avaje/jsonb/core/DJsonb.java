package io.avaje.jsonb.core;

import static io.avaje.json.stream.BufferRecycleStrategy.HYBRID_POOL;
import static io.avaje.jsonb.core.Util.canonicalize;
import static io.avaje.jsonb.core.Util.canonicalizeClass;
import static io.avaje.jsonb.core.Util.removeSubtypeWildcard;
import static java.util.Objects.requireNonNull;

import java.io.InputStream;
import java.io.OutputStream;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

import io.avaje.json.JsonAdapter;
import io.avaje.json.JsonReader;
import io.avaje.json.JsonWriter;
import io.avaje.json.PropertyNames;
import io.avaje.json.stream.BufferRecycleStrategy;
import io.avaje.json.stream.BufferedJsonWriter;
import io.avaje.json.stream.BytesJsonWriter;
import io.avaje.json.stream.JsonOutput;
import io.avaje.json.stream.JsonStream;
import io.avaje.jsonb.AdapterFactory;
import io.avaje.jsonb.JsonType;
import io.avaje.jsonb.JsonView;
import io.avaje.jsonb.Jsonb;
import io.avaje.jsonb.spi.GeneratedComponent;
import io.avaje.jsonb.spi.JsonbComponent;

/**
 * Default implementation of Jsonb.
 */
final class DJsonb implements Jsonb {

  private final CoreAdapterBuilder builder;
  private final JsonStream io;
  private final Map<Type, DJsonType<?>> typeCache = new ConcurrentHashMap<>();
  private final ConcurrentHashMap<ViewKey, JsonView<?>> viewCache = new ConcurrentHashMap<>();
  private final JsonType<Object> anyType;

  DJsonb(
      JsonStream adapter,
      List<AdapterFactory> factories,
      boolean serializeNulls,
      boolean serializeEmpty,
      boolean failOnUnknown,
      boolean failOnNullPrimitives,
      boolean strictPropertyNames,
      Integer parserMaxNumberDigits,
      Integer parserMaxStringBuffer,
      Integer parserMaxRawBuffer,
      boolean mathAsString,
      boolean calendarAsString,
      BufferRecycleStrategy strategy) {

    this.builder = new CoreAdapterBuilder(this, factories, mathAsString, calendarAsString);
    if (adapter != null) {
      this.io = strictPropertyNames ? adapter.withStrictPropertyNames(true) : adapter;
    } else {
      var adapterFactoryOptional = ExtensionLoader.adapterFactory();
      if (adapterFactoryOptional.isPresent()) {
        var stream = adapterFactoryOptional.get().create(serializeNulls, serializeEmpty, failOnUnknown);
        this.io = strictPropertyNames ? stream.withStrictPropertyNames(true) : stream;
      } else {
        var streamBuilder = JsonStream.builder()
          .serializeNulls(serializeNulls)
          .serializeEmpty(serializeEmpty)
          .failOnUnknown(failOnUnknown)
          .failOnNullPrimitives(failOnNullPrimitives)
          .strictPropertyNames(strictPropertyNames)
          .bufferRecycling(strategy);
        if (parserMaxNumberDigits != null) {
          streamBuilder.parserMaxNumberDigits(parserMaxNumberDigits);
        }
        if (parserMaxStringBuffer != null) {
          streamBuilder.parserMaxStringBuffer(parserMaxStringBuffer);
        }
        if (parserMaxRawBuffer != null) {
          streamBuilder.parserMaxRawBuffer(parserMaxRawBuffer);
        }
        this.io = streamBuilder.build();
      }
    }
    this.anyType = type(Object.class);
  }

  @Override
  public String toJson(Object any) {
    return anyType.toJson(any);
  }

  @Override
  public String toJsonPretty(Object any) {
    return anyType.toJsonPretty(any);
  }

  @Override
  public byte[] toJsonBytes(Object any) {
    return anyType.toJsonBytes(any);
  }

  @Override
  public void toJson(Object any, Writer writer) {
    anyType.toJson(any, writer);
  }

  @Override
  public void toJson(Object any, OutputStream outputStream) {
    anyType.toJson(any, outputStream);
  }

  @Override
  public void toJson(Object any, JsonWriter jsonWriter) {
    anyType.toJson(any, jsonWriter);
  }

  @Override
  public void toJson(Object any, JsonOutput jsonOutput) {
    anyType.toJson(any, jsonOutput);
  }

  @Override
  public PropertyNames properties(String... names) {
    return io.properties(names);
  }

  BufferedJsonWriter bufferedWriter() {
    return io.bufferedWriter();
  }

  BytesJsonWriter bufferedWriterAsBytes() {
    return io.bufferedWriterAsBytes();
  }

  @Override
  public JsonWriter writer(Writer writer) {
    return io.writer(writer);
  }

  @Override
  public JsonWriter writer(OutputStream outputStream) {
    return io.writer(outputStream);
  }

  @Override
  public JsonWriter writer(JsonOutput output) {
    return io.writer(output);
  }

  @Override
  public JsonReader reader(Reader reader) {
    return io.reader(reader);
  }

  @Override
  public JsonReader reader(InputStream inputStream) {
    return io.reader(inputStream);
  }

  @Override
  public JsonReader reader(String json) {
    return io.reader(json);
  }

  @Override
  public JsonReader reader(byte[] json) {
    return io.reader(json);
  }

  @Override
  public <T> JsonType<T> type(Class<T> cls) {
    return typeWithCache(cls);
  }

  @Override
  public <T> JsonType<T> type(Type type) {
    return typeWithCache(type);
  }

  @Override
  public <T> JsonType<T> typeOf(Object first) {
    requireNonNull(first);
    return type((Type) first.getClass());
  }

  @SuppressWarnings("unchecked")
  private <T> JsonType<T> typeWithCache(Type type) {
    return (JsonType<T>) typeCache.computeIfAbsent(type, _type -> new DJsonType<>(this, _type, adapter(_type)));
  }

  @Override
  @SuppressWarnings("unchecked")
  public <T> JsonAdapter<T> customAdapter(Class<? extends JsonAdapter<?>> cls) {
    return (JsonAdapter<T>) adapter(cls);
  }

  @Override
  public <T> JsonAdapter<T> adapter(Class<T> cls) {
    Type cacheKey = canonicalizeClass(requireNonNull(cls));
    JsonAdapter<T> result = builder.get(cacheKey);
    if (result != null) {
      return result;
    }
    return builder.build(cacheKey);
  }

  @Override
  public <T> JsonAdapter<T> adapter(Type type) {
    type = removeSubtypeWildcard(canonicalize(requireNonNull(type)));
    Object cacheKey = type;
    JsonAdapter<T> result = builder.get(cacheKey);
    if (result != null) {
      return result;
    }
    return builder.build(type, cacheKey);
  }

  @Override
  public JsonAdapter<String> rawAdapter() {
    return RawAdapter.STR;
  }

  @Override
  public boolean hasAdapter(Class<?> cls) {
    Type cacheKey = canonicalizeClass(requireNonNull(cls));
    return builder.hasAdapter(cacheKey);
  }

  @Override
  public boolean hasAdapter(Type type) {
    type = removeSubtypeWildcard(canonicalize(requireNonNull(type)));
    return builder.hasAdapter(type);
  }

  JsonReader objectReader(Object value) {
    return new ObjectJsonReader(value);
  }

  @SuppressWarnings("unchecked")
  <T> JsonView<T> buildView(final String dsl, final JsonAdapter<T> adapter, final Type type) {
    final ViewKey key = new ViewKey(dsl, type);
    return (JsonView<T>) viewCache.computeIfAbsent(key, o -> {
      try {
        CoreViewBuilder viewBuilder = new CoreViewBuilder(ViewDsl.parse(dsl));
        adapter.viewBuild().build(viewBuilder);
        return viewBuilder.build(this);
      } catch (Exception e) {
        throw new IllegalStateException(e);
      }
    });
  }

  static final class ViewKey {
    private final String dsl;
    private final Type type;

    ViewKey(String dsl, Type type) {
      this.dsl = dsl;
      this.type = type;
    }

    @Override
    public boolean equals(Object o) {
      if (this == o) return true;
      if (o == null || getClass() != o.getClass()) return false;
      ViewKey viewKey = (ViewKey) o;
      return dsl.equals(viewKey.dsl) && type.equals(viewKey.type);
    }

    @Override
    public int hashCode() {
      return Objects.hash(dsl, type);
    }
  }

  /**
   * Implementation of Jsonb.Builder.
   */
  static final class DBuilder implements Jsonb.Builder {

    static final Jsonb DEFAULT = Jsonb.builder().build();

    private final List<AdapterFactory> factories = new ArrayList<>();
    private final List<Type> scalarAdapterTypes = new ArrayList<>();
    private boolean allowScalarAdapters;
    private boolean failOnUnknown;
    private boolean failOnNullPrimitives;
    private boolean strictPropertyNames;
    private Integer parserMaxNumberDigits;
    private Integer parserMaxStringBuffer;
    private Integer parserMaxRawBuffer;
    private boolean mathTypesAsString;
    private boolean calendarAsString;
    private boolean serializeNulls;
    private boolean serializeEmpty = true;
    private JsonStream adapter;
    private BufferRecycleStrategy strategy = HYBRID_POOL;
    private ClassLoader classLoader = Thread.currentThread().getContextClassLoader();

    @Override
    public Builder serializeNulls(boolean serializeNulls) {
      this.serializeNulls = serializeNulls;
      return this;
    }

    @Override
    public Builder serializeEmpty(boolean serializeEmpty) {
      this.serializeEmpty = serializeEmpty;
      return this;
    }

    @Override
    public Builder failOnUnknown(boolean failOnUnknown) {
      this.failOnUnknown = failOnUnknown;
      return this;
    }

    @Override
    public Builder failOnNullPrimitives(boolean failOnNullPrimitives) {
      this.failOnNullPrimitives = failOnNullPrimitives;
      return this;
    }

    @Override
    public Builder strictPropertyNames(boolean strictPropertyNames) {
      this.strictPropertyNames = strictPropertyNames;
      return this;
    }

    @Override
    public Builder parserMaxNumberDigits(int maxNumberDigits) {
      if (maxNumberDigits < 0) {
        throw new IllegalArgumentException("maxNumberDigits must not be negative");
      }
      this.parserMaxNumberDigits = maxNumberDigits;
      return this;
    }

    @Override
    public Builder parserMaxStringBuffer(int maxStringBuffer) {
      if (maxStringBuffer < 0) {
        throw new IllegalArgumentException("maxStringBuffer must not be negative");
      }
      this.parserMaxStringBuffer = maxStringBuffer;
      return this;
    }

    @Override
    public Builder parserMaxRawBuffer(int maxRawBuffer) {
      if (maxRawBuffer < 0) {
        throw new IllegalArgumentException("maxRawBuffer must not be negative");
      }
      this.parserMaxRawBuffer = maxRawBuffer;
      return this;
    }

    @Override
    public Builder mathTypesAsString(boolean mathTypesAsString) {
      this.mathTypesAsString = mathTypesAsString;
      return this;
    }

    @Override
    public Builder calendarAsString(boolean calendarAsString) {
      this.calendarAsString = calendarAsString;
      return this;
    }

    @Override
    public Builder allowScalarAdapters(boolean allowScalarAdapters) {
      this.allowScalarAdapters = allowScalarAdapters;
      return this;
    }

    @Override
    public Builder bufferRecycling(BufferRecycleStrategy strategy) {
      this.strategy = strategy;
      return this;
    }

    @Override
    public Builder adapter(JsonStream streamAdapter) {
      this.adapter = streamAdapter;
      return this;
    }

    @Override
    public Builder add(Type type, AdapterBuilder builder) {
      registerScalarType(type);
      return add(newAdapterFactory(type, builder));
    }

    @Override
    public <T> Builder add(Type type, JsonAdapter<T> jsonAdapter) {
      registerScalarType(type);
      return add(newAdapterFactory(type, jsonAdapter));
    }

    @Override
    public <T> Builder add(Type type, Supplier<JsonAdapter<T>> jsonAdapter) {
      registerScalarType(type);
      return add(newAdapterFactory(type, jsonAdapter));
    }

    @Override
    public Builder add(JsonbComponent component) {
      component.register(this);
      return this;
    }

    @Override
    public Builder add(AdapterFactory factory) {
      requireNonNull(factory);
      factories.add(factory);
      return this;
    }

    @Override
    public Builder classLoader(ClassLoader classLoader) {
      this.classLoader = classLoader;
      return this;
    }

    private void registerComponents() {
      ExtensionLoader.init(classLoader);
      // first register all user defined JsonbComponent
      for (JsonbComponent next : ExtensionLoader.userComponents()) {
        next.register(this);
      }
      for (GeneratedComponent next : ExtensionLoader.generatedComponents()) {
        next.register(this);
      }
    }

    @Override
    public Jsonb build() {
      if (!hasCustomizations()) {
        return DEFAULT;
      }
      registerComponents();
      if (!allowScalarAdapters) {
        rejectDirectScalarAdapters();
      }
      return new DJsonb(adapter, factories, serializeNulls, serializeEmpty, failOnUnknown, failOnNullPrimitives, strictPropertyNames, parserMaxNumberDigits, parserMaxStringBuffer, parserMaxRawBuffer, mathTypesAsString, calendarAsString, strategy);
    }

    private boolean hasCustomizations() {
      return DEFAULT == null
        || adapter != null
        || !factories.isEmpty()
        || failOnUnknown
        || failOnNullPrimitives
        || strictPropertyNames
        || parserMaxNumberDigits != null
        || parserMaxStringBuffer != null
        || parserMaxRawBuffer != null
        || mathTypesAsString
        || calendarAsString
        || serializeNulls
        || !serializeEmpty
        || HYBRID_POOL != strategy;
    }

    private void registerScalarType(Type type) {
      if (isDirectScalar(requireNonNull(type))) {
        scalarAdapterTypes.add(type);
      }
    }

    private void rejectDirectScalarAdapters() {
      if (!scalarAdapterTypes.isEmpty()) {
        throw directScalarAdapterException(scalarAdapterTypes.get(0));
      }
      factories.replaceAll(DirectScalarAdapterGuard::new);
    }

    private static boolean isDirectScalar(Type type) {
      return type == String.class
        || type == Boolean.class
        || type == boolean.class
        || type == Integer.class
        || type == int.class
        || type == Long.class
        || type == long.class
        || type == Double.class
        || type == double.class;
    }

    private static IllegalArgumentException directScalarAdapterException(Type type) {
      return new IllegalArgumentException(
        "Custom adapters are not supported for direct scalar type '" + type.getTypeName()
          + "'. To use them, compile with -Ajsonb.directScalars=false and set Jsonb.builder().allowScalarAdapters(true)");
    }

    private static final class DirectScalarAdapterGuard implements AdapterFactory {

      private final AdapterFactory delegate;

      private DirectScalarAdapterGuard(AdapterFactory delegate) {
        this.delegate = delegate;
      }

      @Override
      public JsonAdapter<?> create(Type type, Jsonb jsonb) {
        final JsonAdapter<?> adapter = delegate.create(type, jsonb);
        if (adapter != null && isDirectScalar(type)) {
          throw directScalarAdapterException(type);
        }
        return adapter;
      }
    }

  static <T> AdapterFactory newAdapterFactory(Type type, JsonAdapter<T> jsonAdapter) {
      requireNonNull(type);
      requireNonNull(jsonAdapter);
      return (targetType, jsonb) -> simpleMatch(type, targetType) ? jsonAdapter : null;
    }

    static <T> AdapterFactory newAdapterFactory(Type type, Supplier<JsonAdapter<T>> jsonAdapter) {
      requireNonNull(type);
      requireNonNull(jsonAdapter);
      return (targetType, jsonb) -> simpleMatch(type, targetType) ? jsonAdapter.get().nullSafe() : null;
    }

    static AdapterFactory newAdapterFactory(Type type, AdapterBuilder builder) {
      requireNonNull(type);
      requireNonNull(builder);
      return (targetType, jsonb) -> simpleMatch(type, targetType) ? builder.build(jsonb).nullSafe() : null;
    }

    private static boolean simpleMatch(Type type, Type targetType) {
      return Util.typesMatch(type, targetType);
    }
  }
}
