import com.mainsim.info.SimDataResponse
import retrofit2.Call
import retrofit2.http.GET
import retrofit2.http.Query



interface ApiService {
    @GET("K/Komal.php")
    fun searchNumber(
        @Query("search") phoneNumber: String,
        @Query("type") type: String = "mobile"
    ): Call<List<SimDataResponse>>  // Changed to List
}