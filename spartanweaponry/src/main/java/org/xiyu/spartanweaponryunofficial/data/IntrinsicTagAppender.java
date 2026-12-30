package org.xiyu.spartanweaponryunofficial.data;

import net.minecraft.data.tags.TagAppender;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagEntry;
import net.minecraft.tags.TagKey;

import java.util.function.Function;

/**
 * 26.4 removed IntrinsicHolderTagsProvider and the object-based {@code TagAppender#add(T...)}; tag appenders only
 * accept {@link ResourceKey}s. This wrapper restores adding registry objects directly by resolving their keys.
 */
public class IntrinsicTagAppender<T> implements TagAppender<T> {
    private final TagAppender<T> delegate;
    private final Function<T, ResourceKey<T>> keyExtractor;

    public IntrinsicTagAppender(TagAppender<T> delegate, Function<T, ResourceKey<T>> keyExtractor) {
        this.delegate = delegate;
        this.keyExtractor = keyExtractor;
    }

    @SafeVarargs
    public final IntrinsicTagAppender<T> add(T... values) {
        for (T value : values)
            this.delegate.add(this.keyExtractor.apply(value));
        return this;
    }

    @Override
    public IntrinsicTagAppender<T> add(ResourceKey<T> element) {
        this.delegate.add(element);
        return this;
    }

    @Override
    public IntrinsicTagAppender<T> addOptional(ResourceKey<T> element) {
        this.delegate.addOptional(element);
        return this;
    }

    @Override
    public IntrinsicTagAppender<T> addTag(TagKey<T> tag) {
        this.delegate.addTag(tag);
        return this;
    }

    @Override
    public IntrinsicTagAppender<T> addOptionalTag(TagKey<T> tag) {
        this.delegate.addOptionalTag(tag);
        return this;
    }

    @SafeVarargs
    @Override
    public final IntrinsicTagAppender<T> addTags(TagKey<T>... tags) {
        for (TagKey<T> tag : tags)
            this.delegate.addTag(tag);
        return this;
    }

    @Override
    public IntrinsicTagAppender<T> add(TagEntry entry) {
        this.delegate.add(entry);
        return this;
    }

    @Override
    public IntrinsicTagAppender<T> replace(boolean value) {
        this.delegate.replace(value);
        return this;
    }

    @Override
    public IntrinsicTagAppender<T> remove(ResourceKey<T> element) {
        this.delegate.remove(element);
        return this;
    }

    @Override
    public IntrinsicTagAppender<T> remove(TagKey<T> tag) {
        this.delegate.remove(tag);
        return this;
    }
}
