using System;
using System.Net.Http;
using System.Net.Http.Headers;
using System.Text.Json;
using System.Threading.Tasks;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;
using Microsoft.AspNetCore.Mvc.RazorPages;

namespace WebFreshMart.Pages.Admin
{
    [Authorize(Policy = "AdminOnly")]
    public class ProductsModel : PageModel
    {
        private readonly IHttpClientFactory _httpClientFactory;

        public ProductsModel(IHttpClientFactory httpClientFactory, ILogger<ProductsModel> logger)
        {
            _httpClientFactory = httpClientFactory;
        }

        public ProductPageDto ProductPage { get; set; } = new ProductPageDto { Products = new List<ProductDto>() };
        public int CurrentPage { get; set; }
        public int TotalPages { get; set; }
        public int PageSize { get; set; } = 10;
        public string Sort { get; set; } = "productId,asc";

        public async Task<IActionResult> OnGetAsync(int page = 0, int size = 10, string sort = "productId,asc")
        {
            var client = _httpClientFactory.CreateClient();
            client.BaseAddress = new Uri("http://localhost:8080/api/v1/");
            client.DefaultRequestHeaders.Add("Accept", "application/json");

            try
            {
                var query = $"?page={page}&size={size}&sort={sort}";
                var response = await client.GetAsync($"products/n{query}");
                response.EnsureSuccessStatusCode();
                var content = await response.Content.ReadAsStringAsync();

                ProductPage = JsonSerializer.Deserialize<ProductPageDto>(
                    content,
                    new JsonSerializerOptions { PropertyNameCaseInsensitive = true }
                );

                if (ProductPage == null || ProductPage.Products == null)
                {
                    ModelState.AddModelError(string.Empty, "Dữ liệu sản phẩm không hợp lệ hoặc rỗng.");
                    return Page();
                }

                CurrentPage = ProductPage.CurrentPage;
                TotalPages = ProductPage.TotalPages;
                PageSize = ProductPage.PageSize;
                Sort = sort;

            }
            catch (HttpRequestException ex)
            {
                ModelState.AddModelError(string.Empty, $"Lỗi khi lấy danh sách sản phẩm: {ex.Message}");
                return Page();
            }
            catch (JsonException ex)
            {
                ModelState.AddModelError(string.Empty, $"Lỗi khi xử lý dữ liệu sản phẩm: {ex.Message}");
                return Page();
            }
            catch (Exception ex)
            {
                ModelState.AddModelError(string.Empty, $"Lỗi không xác định: {ex.Message}");
                return Page();
            }

            return Page();
        }

        public async Task<IActionResult> OnPostDeleteAsync(int id)
        {
            var client = _httpClientFactory.CreateClient();
            client.BaseAddress = new Uri("http://localhost:8080/api/v1/");
            var token = Request.Cookies["AuthToken"];
            if (string.IsNullOrEmpty(token))
            {
                return RedirectToPage("/Login");
            }

            client.DefaultRequestHeaders.Authorization = new AuthenticationHeaderValue("Bearer", token);

            try
            {
                var response = await client.DeleteAsync($"products/{id}");
                if (response.IsSuccessStatusCode)
                {
                    TempData["Success"] = "Xóa sản phẩm thành công";
                    return RedirectToPage();
                }
                else
                {
                    var error = await response.Content.ReadAsStringAsync();
                    ModelState.AddModelError(string.Empty, $"Không thể xóa sản phẩm. Lỗi: {error}");
                }
            }
            catch (HttpRequestException ex)
            {
                ModelState.AddModelError(string.Empty, $"Lỗi khi xóa sản phẩm: {ex.Message}");
            }

            return Page();
        }
    }

    public class ProductDto
    {
        public int? ProductId { get; set; }
        public string Name { get; set; }
        public int? CategoryId { get; set; }
        public int? ManufacturerId { get; set; }
        public decimal Price { get; set; }
        public decimal SalePrice { get; set; }
        public decimal? Weight { get; set; }
        public bool IsOrganic { get; set; }
        public string Certification { get; set; }
        public string Description { get; set; }
        public int? StockQuantity { get; set; }
        public double? Rating { get; set; }
        public int? ReviewCount { get; set; }
        public bool IsBestSeller { get; set; }
        public bool IsDeleted { get; set; }
        public DateTime? CreatedAt { get; set; } // Thêm để khớp với backend
        public DateTime? UpdatedAt { get; set; } // Thêm để khớp với backend
        public IFormFile[]? Images { get; set; }
        public List<string>? ImageUrls { get; set; }
        public List<long>? ImageIds { get; set; }
    }

    public class ProductPageDto
    {
        public List<ProductDto> Products { get; set; }
        public int CurrentPage { get; set; }
        public long TotalItems { get; set; }
        public int TotalPages { get; set; }
        public int PageSize { get; set; }
    }
}