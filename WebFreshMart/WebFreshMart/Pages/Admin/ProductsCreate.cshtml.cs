using Microsoft.AspNetCore.Mvc;
using Microsoft.AspNetCore.Mvc.RazorPages;
using System.Threading.Tasks;
using System.Net.Http;
using System.Text;
using System.Text.Json;
using System.Net.Http.Headers;
using Microsoft.Extensions.Logging;
using System;
using Microsoft.AspNetCore.Mvc.Rendering;
using static WebFreshMart.Pages.Admin.CategoriesModel;
using static WebFreshMart.Pages.Admin.ManufacturersModel;
using Microsoft.AspNetCore.Authorization;

namespace WebFreshMart.Pages.Admin
{
    [Authorize(Policy = "AdminOnly")]
    public class ProductsCreateModel : PageModel
    {
        private readonly HttpClient _httpClient;
        private readonly ILogger<ProductsCreateModel> _logger;

        public ProductsCreateModel(IHttpClientFactory httpClientFactory, ILogger<ProductsCreateModel> logger)
        {
            _httpClient = httpClientFactory.CreateClient();
            _httpClient.BaseAddress = new Uri("http://localhost:8080/api/v1/"); // API backend
            _logger = logger;
        }

        [BindProperty]
        public ProductDto Product { get; set; } = new ProductDto();
        [BindProperty(Name = "images")]
        public List<IFormFile> ImageFiles { get; set; }
        public List<SelectListItem> Categories { get; set; } = new List<SelectListItem>();
        public List<SelectListItem> Manufacturers { get; set; } = new List<SelectListItem>();

        public async Task<IActionResult> OnGetAsync()
        {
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

            return Page();
        }

        public async Task<IActionResult> OnPostAsync()
        {
            _logger.LogInformation("OnPostAsync called at {Time}", DateTime.Now);

            if (!ModelState.IsValid)
            {
                _logger.LogWarning("ModelState is invalid: {Errors}", ModelState.Values.SelectMany(v => v.Errors).Select(e => e.ErrorMessage));
                return Page();
            }

            // Kiểm tra binding
            _logger.LogInformation("Product: Name={Name}, CategoryId={CategoryId}, Price={Price}",
                Product.Name, Product.CategoryId, Product.Price);
            _logger.LogInformation("ImageFiles count: {Count}", ImageFiles?.Count ?? 0);

            // Lấy token từ cookie
            var token = Request.Cookies["AuthToken"];
            if (string.IsNullOrEmpty(token))
            {
                _logger.LogWarning("No JWT token found in cookie");
                return RedirectToPage("/Login");
            }

            _httpClient.DefaultRequestHeaders.Authorization = new AuthenticationHeaderValue("Bearer", token);

            using var formData = new MultipartFormDataContent();

            // 1. Chuyển ProductDto sang JSON (không bao gồm Images/ImageUrls)
            var productJson = JsonSerializer.Serialize(Product, new JsonSerializerOptions { PropertyNamingPolicy = JsonNamingPolicy.CamelCase });
            _logger.LogInformation("Serialized Product JSON: {Json}", productJson);
            var productContent = new StringContent(productJson, Encoding.UTF8, "application/json");
            formData.Add(productContent, "product");

            // 2. Thêm các file ảnh
            if (ImageFiles != null && ImageFiles.Count > 0)
            {
                foreach (var file in ImageFiles)
                {
                    _logger.LogInformation("Adding file: {FileName}, Size={Size}, ContentType={ContentType}",
                        file.FileName, file.Length, file.ContentType);
                    var streamContent = new StreamContent(file.OpenReadStream());
                    streamContent.Headers.ContentType = new MediaTypeHeaderValue(file.ContentType);
                    formData.Add(streamContent, "images", file.FileName); // Tên "images" khớp với backend
                }
            }
            else
            {
                _logger.LogWarning("No image files provided");
            }

            // 3. Gửi POST sang backend
            _logger.LogInformation("Sending POST request to /products");
            var response = await _httpClient.PostAsync("products", formData);

            _logger.LogInformation("Response Status: {StatusCode}, Reason: {Reason}",
                (int)response.StatusCode, response.ReasonPhrase);

            if (response.IsSuccessStatusCode)
            {
                var responseContent = await response.Content.ReadAsStringAsync();
                _logger.LogInformation("Response Content: {Content}", responseContent);
                TempData["Success"] = "Tạo sản phẩm thành công!";
                return RedirectToPage("/Admin/Products");
            }
            else
            {
                var errorMsg = await response.Content.ReadAsStringAsync();
                _logger.LogError("Failed to create product: {Error}", errorMsg);
                ModelState.AddModelError(string.Empty, $"Lỗi: {errorMsg}");
                return Page();
            }
        }
    }
}