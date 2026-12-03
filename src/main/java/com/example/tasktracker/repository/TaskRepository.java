package com.example.tasktracker.repository;

import com.example.tasktracker.model.Task;
import com.example.tasktracker.model.TaskStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TaskRepository extends JpaRepository<Task, Long> {

    /**
     * left join fetch: без open-in-view категории приходится подтягивать
     * сразу в одной транзакции, иначе при отрисовке DTO будет
     * LazyInitializationException.
     */
    @Query("select t from Task t left join fetch t.category")
    List<Task> findAllWithCategory();

    @Query("select t from Task t left join fetch t.category where t.status = :status order by t.id desc")
    List<Task> findByStatusWithCategory(@Param("status") TaskStatus status);

    /**
     * Ищет задачи вместе с названием категории — join-запрос из README.
     * JPQL сам порождает LEFT JOIN к таблице category.
     */
    @Query("select t.title, t.status, t.createdAt, c.name from Task t left join t.category c order by t.id")
    List<Object[]> findAllWithCategoryName();
}
