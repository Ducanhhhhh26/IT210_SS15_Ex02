package springboot.ss15;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

    // Tìm kiếm sản phẩm theo danh mục, giá <= maxPrice và tồn kho > 0
    List<Product> findByCategoryAndPriceLessThanEqualAndStockQuantityGreaterThan(
        String category,
        Double maxPrice,
        Integer minStock
    );
}
