/*
 * UserRepository.java — JPA Repository 接口
 *
 * 对应论文：代码清单 4-6（第 4.3.3 节）
 *
 * 关键机制（论文第 4.3.3 节详细说明）：
 *   这个接口不需要实现类。Spring Data JPA 在运行时通过 JDK 动态代理
 *   自动生成实现类，方法名即查询语句：
 *     — findByUsername("zhangsan") → SELECT * FROM users WHERE username = 'zhangsan'
 *     — existsByUsername("zhangsan") → SELECT COUNT(*) FROM users WHERE username = 'zhangsan'
 *
 * 对比：
 *   — C/CGI：find_user_by_username() 需要手动遍历数组、比较字符串
 *   — Java SE：在 List<User> 中手动循环查找
 *   — Spring Boot：一行接口方法声明，JPA 自动生成 SQL + 执行 + 结果映射
 */

package com.example.demo.repository;

import com.example.demo.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    /**
     * 根据用户名查找用户
     * Spring Data JPA 自动解析方法名生成 SQL：
     * SELECT * FROM users WHERE username = ?
     */
    Optional<User> findByUsername(String username);

    /**
     * 检查用户名是否已存在
     * 自动生成：SELECT COUNT(*) FROM users WHERE username = ?
     */
    boolean existsByUsername(String username);
}
