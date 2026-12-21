package io.avaje.jsonb.core;

import io.avaje.json.JsonReader;
import io.avaje.json.PropertyNames;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * JsonReader with a source of java objects, Map, Collection etc.
 */
final class ObjectJsonReader implements JsonReader {

  private final Object source;
  private Object currentValue;
  private String lastFieldName;
  private Iterator<?> collectionIterator;
  private Iterator<Map.Entry<String, Object>> mapIterator;
  private final ArrayDeque<Iterator<?>> collectionStack = new ArrayDeque<>();
  private final ArrayDeque<Iterator<Map.Entry<String, Object>>> mapStack = new ArrayDeque<>();

  ObjectJsonReader(Object source) {
    this.source = source;
    this.currentValue = source;
  }

  @Override
  public <T> T unwrap(Class<T> type) {
    throw new UnsupportedOperationException();
  }

  @Override
  public void unmappedField(String fieldName) {
    // do nothing
  }

  @Override
  public void close() {
    // do nothing
  }

  @Override
  public void skipValue() {
    // do nothing
  }

  @Override
  public void beginArray() {
    if (collectionIterator != null) {
      collectionStack.addFirst(collectionIterator);
    }
    collectionIterator = ((Collection<?>) currentValue).iterator();
  }

  @Override
  public void endArray() {
    collectionIterator = collectionStack.pollFirst();
  }

  @Override
  public boolean hasNextElement() {
    if (collectionIterator.hasNext()) {
      currentValue = collectionIterator.next();
      return true;
    }
    return false;
  }

  @SuppressWarnings("unchecked")
  @Override
  public void beginObject() {
    Map<String, Object> map = (Map<String, Object>) currentValue;
    if (mapIterator != null) {
      mapStack.addFirst(mapIterator);
    }
    mapIterator = map.entrySet().iterator();
  }

  @Override
  public void beginObject(PropertyNames names) {
    beginObject();
  }

  @Override
  public void endObject() {
    mapIterator = mapStack.pollFirst();
  }

  @Override
  public boolean hasNextField() {
    return mapIterator.hasNext();
  }

  @Override
  public String nextField() {
    final Map.Entry<String, Object> mapEntry = mapIterator.next();
    currentValue = mapEntry.getValue();
    return mapEntry.getKey();
  }

  @Override
  public int nextFieldHash() {
    lastFieldName = nextField();
    return JsonReader.nameHash(lastFieldName);
  }

  @Override
  public int nextFieldHash(PropertyNames names) {
    lastFieldName = nextField();
    return names.knownHash(lastFieldName);
  }

  @Override
  public String lastFieldName() {
    return lastFieldName;
  }

  @Override
  public boolean readBoolean() {
    if (currentValue instanceof Boolean) {
      return (Boolean) currentValue;
    }
    return Boolean.parseBoolean(currentValue.toString());
  }

  @Override
  public int readInt() {
    if (currentValue instanceof Integer) {
      return (Integer) currentValue;
    }
    return Integer.parseInt(currentValue.toString());
  }

  @Override
  public long readLong() {
    if (currentValue instanceof Long) {
      return (Long) currentValue;
    }
    return Long.parseLong(currentValue.toString());
  }

  @Override
  public double readDouble() {
    if (currentValue instanceof Double) {
      return (Double) currentValue;
    }
    return Double.parseDouble(currentValue.toString());
  }

  @Override
  public String readString() {
    if (currentValue instanceof String) {
      return (String) currentValue;
    }
    return currentValue.toString();
  }

  @Override
  public String readRaw() {
    return readString();
  }

  @Override
  public BigDecimal readDecimal() {
    if (currentValue instanceof BigDecimal) {
      return (BigDecimal) currentValue;
    }
    return new BigDecimal(currentValue.toString());
  }

  @Override
  public BigInteger readBigInteger() {
    if (currentValue instanceof BigInteger) {
      return (BigInteger) currentValue;
    }
    return new BigInteger(currentValue.toString());
  }

  @Override
  public byte[] readBinary() {
    return (byte[]) currentValue;
  }

  @Override
  public boolean isNullValue() {
    return currentValue == null;
  }

  @Override
  public String location() {
    // not maintaining a path at this point
    return "unknown";
  }

  @Override
  public Token currentToken() {
    if (currentValue instanceof List) {
      return Token.BEGIN_ARRAY;
    } else if (currentValue instanceof Map) {
      return Token.BEGIN_OBJECT;
    } else if (currentValue instanceof String || currentValue instanceof byte[]) {
      return Token.STRING;
    } else if (currentValue instanceof Integer || currentValue instanceof Long || currentValue instanceof Double || currentValue instanceof BigDecimal || currentValue instanceof BigInteger) {
      return Token.NUMBER;
    } else if (currentValue instanceof Boolean) {
      return Token.BOOLEAN;
    } else if (currentValue == null) {
      return Token.NULL;
    } else {
      throw new IllegalStateException("Unrecognized type " + currentValue);
    }
  }

  @Override
  public String toString() {
    return String.valueOf(source);
  }
}
