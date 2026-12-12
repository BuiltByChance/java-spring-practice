package study;

import org.apache.ibatis.annotations.*;

@Mapper
public interface StockMapper {
    @Select("SELECT stock FROM catalog_book WHERE id = #{id}")
    Integer left(@Param("id") int id);

    @Update("""
        UPDATE catalog_book SET stock = stock - 1, revision = revision + 1
        WHERE id = #{id} AND stock > 0 AND revision = #{version}
        """)
    int borrow(@Param("id") int id, @Param("version") long version);
}
