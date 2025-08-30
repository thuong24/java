using Microsoft.AspNetCore.Mvc;
using Microsoft.AspNetCore.Mvc.RazorPages;
using System.Threading.Tasks;
using System.Net.Http;
using System.Text;
using System.Text.Json;
using System.Net.Http.Headers;
using Microsoft.Extensions.Logging;
using System;
using System.Collections.Generic;
using System.Linq;
using Microsoft.AspNetCore.Mvc.Rendering;
using static WebFreshMart.Pages.Admin.CategoriesModel;
using static WebFreshMart.Pages.Admin.ManufacturersModel;
using Microsoft.AspNetCore.Authorization;

namespace WebFreshMart.Pages.Admin
{
    [Authorize(Policy = "AdminOnly")]
    public class ProductsEditModel : PageModel
    {
        private readonly HttpClient _httpClient;
        private readonly ILogger<ProductsEditModel> _logger;

        public ProductsEditModel(IHttpClientFactory httpClientFactory, ILogger<ProductsEditModel> logger)
        {
            _httpClient = httpClientFactory.CreateClient();
            _httpClient.BaseAddress = new Uri("http://localhost:8080/api/v1/"); // API backend
            _logger = logger;
        }

        [BindProperty]
        public ProductDto Product { get; set; } = new ProductDto();
        [BindProperty(Name = "images")]
        public List<IFormFile> ImageFiles { get; set; }
        [BindProperty]
        public string ImageIdsToRemoveJson { get; set; } = "[]"; // Danh sách ID hình cần xóa dưới dạng JSON
        public List<SelectListItem> Categories { get; set; } = new List<SelectListItem>();
        public List<SelectListItem> Manufacturers { get; set; } = new List<SelectListItem>();

        public async Task<IActionResult> OnGetAsync(int id)
        {
            var token = Request.Cookies["AuthToken"];
            if (string.IsNullOrEmpty(token))
            {
                return RedirectToPage("/Login");
            }

            _httpClient.DefaultRequestHeaders.Authorization = new AuthenticationHeaderValue("Bearer", token);

            var categoriesResponse = await _httpClient.GetAsync("categories/n");
            if (categoriesResponse.IsSuccessStatusCode)
            {
                var categoriesContent = await categoriesResponse.Content.ReadAsStringAsync();
                var categoriesData = JsonSerializer.Deserialize<List<CategoryDto>>(categoriesContent,
                    new JsonSerializerOptions { PropertyNameCaseInsensitive = true }) ?? new List<CategoryDto>();
                Categories = categoriesData.Select(c => new SelectListItem
                {
                    Value = c.Id.ToString(),
                    Text = c.Name
                }).ToList();
                Categories.Insert(0, new SelectListItem { Value = "0", Text = "Không có danh mục" });
            }
            else
            {
                _logger.LogError("Failed to fetch categories. Status: {StatusCode}, Content: {Content}",
                    (int)categoriesResponse.StatusCode, await categoriesResponse.Content.ReadAsStringAsync());
                ModelState.AddModelError(string.Empty, "Không thể tải danh sách danh mục.");
            }

            // Lấy danh sách Manufacturers (lọc ManufacturerId > 0 nếu cần)
            var manufacturersResponse = await _httpClient.GetAsync("manufacturers/n");
            if (manufacturersResponse.IsSuccessStatusCode)
            {
                var manufacturersContent = await manufacturersResponse.Content.ReadAsStringAsync();
                var manufacturersData = JsonSerializer.Deserialize<List<ManufacturerDto>>(manufacturersContent,
                    new JsonSerializerOptions { PropertyNameCaseInsensitive = true }) ?? new List<ManufacturerDto>();
                // Lọc các nhà sản xuất hợp lệ (ví dụ: ManufacturerId > 0)
                Manufacturers = manufacturersData.Where(m => m.ManufacturerId > 0).Select(m => new SelectListItem
                {
                    Value = m.ManufacturerId.ToString(),
                    Text = m.Name
                }).ToList();
                Manufacturers.Insert(0, new SelectListItem { Value = "0", Text = "Không có nhà sản xuất" });
            }
            else
            {
                _logger.LogError("Failed to fetch manufacturers. Status: {StatusCode}, Content: {Content}",
                    (int)manufacturersResponse.StatusCode, await manufacturersResponse.Content.ReadAsStringAsync());
                ModelState.AddModelError(string.Empty, "Không thể tải danh sách nhà sản xuất.");
            }

            var response = await _httpClient.GetAsync($"products/n/{id}");
            if (response.IsSuccessStatusCode)
            {
                var content = await response.Content.ReadAsStringAsync();
                Product = JsonSerializer.Deserialize<ProductDto>(content, new JsonSerializerOptions { PropertyNameCaseInsensitive = true }) ?? new ProductDto();
                Product.ProductId = id; // Đảm bảo ProductId được gán từ id
                Product.ImageIds = Product.ImageIds ?? new List<long>();
                Product.ImageUrls = Product.ImageUrls ?? new List<string>();
                _logger.LogInformation("Loaded Product: {Product}", Product);
                return Page();
            }
            else
            {
                var errorMsg = await response.Content.ReadAsStringAsync();
                _logger.LogError("Failed to load product {Id}: {Error}", id, errorMsg);
                ModelState.AddModelError(string.Empty, $"Loi: {errorMsg}");
                Product = new ProductDto { ProductId = id, ImageIds = new List<long>(), ImageUrls = new List<string>() };
                return Page();
            }
            
        }

        public async Task<IActionResult> OnPostAsync(int id)
        {
            _logger.LogInformation("Kiem tra ModelState.IsValid");
            if (!ModelState.IsValid)
            {
                _logger.LogWarning("ModelState khong hop le. Loi: " + string.Join(", ", ModelState.Values.SelectMany(v => v.Errors).Select(e => e.ErrorMessage)));
                return Page();
            }

            if (Product.ProductId == null)
            {
                Product.ProductId = id;
                _logger.LogInformation("Da gan ProductId tu id: {Id}", id);
            }

            var token = Request.Cookies["AuthToken"];
            if (string.IsNullOrEmpty(token))
            {
                _logger.LogWarning("Khong tim thay token JWT trong cookie");
                return RedirectToPage("/Login");
            }

            _httpClient.DefaultRequestHeaders.Authorization = new AuthenticationHeaderValue("Bearer", token);

            using var formData = new MultipartFormDataContent();

            // 1. Chuyen ProductDto sang JSON, loai bo ImageUrls
            var productJson = JsonSerializer.Serialize(new
            {
                Product.ProductId,
                Product.Name,
                Product.CategoryId,
                Product.ManufacturerId,
                Product.Price,
                Product.SalePrice,
                Product.Weight,
                Product.IsOrganic,
                Product.Certification,
                Product.Description,
                Product.StockQuantity,
                Product.Rating,
                Product.ReviewCount,
                Product.IsBestSeller,
                Product.IsDeleted
            }, new JsonSerializerOptions { PropertyNamingPolicy = JsonNamingPolicy.CamelCase });
            var productContent = new StringContent(productJson, Encoding.UTF8, "application/json");
            formData.Add(productContent, "product");
            _logger.LogInformation("Du lieu JSON gui di: {Json}", productJson);

            // 2. Gui danh sach anh bi xoa dưới dạng JSON mảng
            if (!string.IsNullOrEmpty(ImageIdsToRemoveJson) && ImageIdsToRemoveJson != "[]")
            {
                formData.Add(new StringContent(ImageIdsToRemoveJson, Encoding.UTF8, "application/json"), "imageIdsToRemoveJson");
                _logger.LogInformation("Danh sach anh bi xoa (imageIds): {ImageIdsToRemove}", ImageIdsToRemoveJson);
            }

            // 3. Gui anh moi
            if (ImageFiles != null && ImageFiles.Count > 0)
            {
                foreach (var file in ImageFiles)
                {
                    var streamContent = new StreamContent(file.OpenReadStream());
                    streamContent.Headers.ContentType = new MediaTypeHeaderValue(file.ContentType);
                    formData.Add(streamContent, "images", file.FileName);
                }
                _logger.LogInformation("So luong anh moi duoc them: {ImageCount}", ImageFiles.Count);
            }

            // 4. Gui PUT request
            _logger.LogInformation("Dang gui PUT request den: products/{id}", id);
            var response = await _httpClient.PutAsync($"products/{id}", formData);

            if (response.IsSuccessStatusCode)
            {
                var responseContent = await response.Content.ReadAsStringAsync();
                _logger.LogInformation("Cap nhat san pham thanh cong. Response: {Response}", responseContent);
                TempData["Success"] = "Cap nhat san pham thanh cong!";
                return RedirectToPage("/Admin/Products");
            }
            else
            {
                var errorMsg = await response.Content.ReadAsStringAsync();
                _logger.LogError("Loi khi cap nhat san pham. Status: {StatusCode}, Message: {Error}", response.StatusCode, errorMsg);
                ModelState.AddModelError(string.Empty, $"Loi: {errorMsg}");
                return Page();
            }
        }
    }

   
}