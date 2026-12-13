package io.github.mmarinschek.obfuscation.api;

import java.util.Objects;

public abstract class MaxLengthKey {

    private MaxLengthKey() {}

    public static final class ByFieldName extends MaxLengthKey {
        private final String fieldName;

        public ByFieldName(String fieldName) {
            this.fieldName = Objects.requireNonNull(fieldName, "fieldName");
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;
            ByFieldName that = (ByFieldName) o;
            return fieldName.equals(that.fieldName);
        }

        @Override
        public int hashCode() {
            return fieldName.hashCode();
        }

        @Override
        public String toString() {
            return "MaxLengthKey.ByFieldName[" + fieldName + "]";
        }
    }

    public static final class ByContentGroup extends MaxLengthKey {
        private final String contentGroup;

        public ByContentGroup(String contentGroup) {
            this.contentGroup = Objects.requireNonNull(contentGroup, "contentGroup");
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;
            ByContentGroup that = (ByContentGroup) o;
            return contentGroup.equals(that.contentGroup);
        }

        @Override
        public int hashCode() {
            return contentGroup.hashCode();
        }

        @Override
        public String toString() {
            return "MaxLengthKey.ByContentGroup[" + contentGroup + "]";
        }
    }

    public static MaxLengthKey forFieldName(String fieldName) {
        return new ByFieldName(fieldName);
    }

    public static MaxLengthKey forContentGroup(String contentGroup) {
        return new ByContentGroup(contentGroup);
    }

    public static MaxLengthKey forMapping(FieldMapping mapping) {
        if (mapping.getContentGroup() != null) {
            return forContentGroup(mapping.getContentGroup());
        }
        return forFieldName(mapping.getField());
    }
}
