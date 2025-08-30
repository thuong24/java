using Microsoft.AspNetCore.Http;
using Microsoft.AspNetCore.Mvc;
using System.Net.Http;
using System.Text.Json;
using System.Threading.Tasks;

namespace WebFreshMart.Controllers
{
    [Route("cart")]
    public class CartController : Controller
    {
        private readonly IHttpClientFactory _httpClientFactory;

        public CartController(IHttpClientFactory httpClientFactory)
        {
            _httpClientFactory = httpClientFactory;
        }

        [HttpGet("sync")]
        public async Task<IActionResult> SyncCart()
        {
            var sessionId = Request.Cookies["sessionId"];
            var userId = Request.Cookies["UserId"];

            if (string.IsNullOrEmpty(sessionId) || string.IsNullOrEmpty(userId))
            {
                return BadRequest("Thiếu thông tin đăng nhập hoặc session.");
            }

            var client = _httpClientFactory.CreateClient();
            var url = $"http://localhost:8080/api/v1/carts?userId={userId}&sessionId={sessionId}";
            Console.WriteLine($"[DEBUG] Gọi API: {url}");

            try
            {
                var response = await client.GetAsync(url);
                if (!response.IsSuccessStatusCode)
                {
                    Console.WriteLine($"[ERROR] API trả về lỗi: {response.StatusCode}");
                    return StatusCode((int)response.StatusCode, "Không lấy được giỏ hàng từ API.");
                }

                var json = await response.Content.ReadAsStringAsync();
                Console.WriteLine($"[DEBUG] Dữ liệu trả về: {json}");

                // Lưu JSON vào Session
                HttpContext.Session.SetString("CartData", json);

                return Ok(new { message = "Đồng bộ giỏ hàng thành công", data = json });
            }
            catch (HttpRequestException ex)
            {
                Console.WriteLine($"[ERROR] Lỗi kết nối API: {ex.Message}");
                return StatusCode(500, "Không kết nối được tới API giỏ hàng.");
            }
            catch (Exception ex)
            {
                Console.WriteLine($"[ERROR] Lỗi không xác định: {ex.Message}");
                return StatusCode(500, "Đã xảy ra lỗi khi đồng bộ giỏ hàng.");
            }
        }

        [HttpDelete("{cartId}/items/{cartItemId}")]
        public async Task<IActionResult> RemoveItem(long cartId, long cartItemId)
        {
            var sessionId = Request.Cookies["sessionId"];
            var userId = Request.Cookies["UserId"];

            if (string.IsNullOrEmpty(sessionId) || string.IsNullOrEmpty(userId))
            {
                return BadRequest("Thiếu thông tin đăng nhập hoặc session.");
            }

            var client = _httpClientFactory.CreateClient();
            var url = $"http://localhost:8080/api/v1/carts/n/{cartId}/items/{cartItemId}?userId={userId}&sessionId={sessionId}";
            Console.WriteLine($"[DEBUG] Gọi API DELETE: {url}");

            try
            {
                var response = await client.DeleteAsync(url);
                if (!response.IsSuccessStatusCode)
                {
                    Console.WriteLine($"[ERROR] Xóa thất bại: {response.StatusCode}");
                    return StatusCode((int)response.StatusCode, "Không thể xóa sản phẩm khỏi giỏ hàng.");
                }

                await SyncCart();
                return Ok(new { message = "Xóa sản phẩm thành công" });
            }
            catch (HttpRequestException ex)
            {
                Console.WriteLine($"[ERROR] Lỗi kết nối API khi xóa: {ex.Message}");
                return StatusCode(500, "Không kết nối được tới API giỏ hàng.");
            }
            catch (Exception ex)
            {
                Console.WriteLine($"[ERROR] Lỗi không xác định khi xóa: {ex.Message}");
                return StatusCode(500, "Đã xảy ra lỗi khi xóa sản phẩm khỏi giỏ hàng.");
            }
        }
    }
}
