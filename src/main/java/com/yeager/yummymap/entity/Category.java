package com.yeager.yummymap.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;

import java.time.Instant;
import java.util.List;

@Entity
@Table(
        name = "categories",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_categories_slug", columnNames = "slug"),
                @UniqueConstraint(name = "uq_categories_title", columnNames = "title")
        },
        indexes = {
                @Index(name = "idx_categories_parent_category_id", columnList = "parent_category_id")
        }
)
@Getter
@Setter
@ToString(exclude = {"parentCategory", "children"})
@EqualsAndHashCode(of = {"categoryId"})
public class Category {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "category_id", nullable = false)
    private Long categoryId;

    @Column(name = "slug", nullable = false)
    private String slug;

    @Column(name = "title", nullable = false)
    private String title;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_category_id")
    private Category parentCategory;

    @OneToMany(mappedBy = "parentCategory")
    private List<Category> children;

    @Generated(event = {EventType.INSERT})
    @Column(
            name = "created_at",
            nullable = false,
            insertable = false,
            updatable = false,
            columnDefinition = "TIMESTAMP(6) DEFAULT CURRENT_TIMESTAMP(6)"
    )
    private Instant createdAt;
}
