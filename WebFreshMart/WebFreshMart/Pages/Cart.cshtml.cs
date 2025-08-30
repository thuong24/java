using Microsoft.AspNetCore.Mvc.RazorPages;
using Microsoft.AspNetCore.Http;
using System.Text.Json;
using System.Net.Http;
using System.Threading.Tasks;

namespace WebFreshMart.Pages
{
    public class CartModel : PageModel
    {
        private readonly HttpClient _httpClient;

        public CartModel(IHttpClientFactory httpClientFactory)
        {
            _httpClient = httpClientFactory.CreateClient();
        }

        public CartViewModel Cart { get; set; } = new();

        public async Task OnGetAsync()
        {
            var sessionId = Request.Cookies["sessionId"];
            var UserId = Request.Cookies["UserId"];
            // Gọi API để lấy cart
            var response = await _httpClient.GetAsync(
                $"http://localhost:8080/api/v1/carts?userId={UserId}&sessionId={sessionId}"
            );

            if (response.IsSuccessStatusCode)
            {
                var json = await response.Content.ReadAsStringAsync();
                Cart = JsonSerializer.Deserialize<CartViewModel>(json, new JsonSerializerOptions
                {
                    PropertyNameCaseInsensitive = true
                });

            }
            else
            {
                Cart = new CartViewModel();
            }
        }

        public class CartItemViewModel
        {
            public long Id { get; set; }
            public long ProductId { get; set; }
            public string ProductName { get; set; }
            public string ImageUrl { get; set; }
            public decimal Price { get; set; }
            public int Quantity { get; set; }
        }

        public class CartViewModel
        {            
            public long CartId { get; set; }
            public decimal TotalPrice { get; set; }
            public List<CartItemViewModel> Items { get; set; } = new();
        }
    }
}
