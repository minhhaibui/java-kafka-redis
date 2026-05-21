# Tuần 3 — Spring Data JPA + Hibernate

**Mục tiêu**: hiểu sâu N+1, lock optimistic/pessimistic. Build foundation cho project `mini-booking-platform`.

## 6 bài

| Bài | Chủ đề |
|---|---|
| [01](bai-01-entity-mapping/) | @Entity, @OneToMany, @ManyToOne, @ManyToMany, cascade |
| [02](bai-02-persistence-context-cache/) | EntityManager, 1st level cache, flush, dirty checking |
| [03](bai-03-lazy-eager-n-plus-1/) | LAZY vs EAGER, N+1 problem, JOIN FETCH, @EntityGraph |
| [04](bai-04-jpql-projection/) | JPQL, native query, DTO projection, @Query |
| [05](bai-05-optimistic-pessimistic-lock/) | @Version, SELECT FOR UPDATE — nền cho booking race condition |
| [06](bai-06-project-booking-crud/) | **PROJECT**: setup `mini-booking-platform` CRUD |
