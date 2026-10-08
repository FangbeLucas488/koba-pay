// Registers stateless module mappers without coupling persistence entities to REST.
package ci.architectjuniors.kobapay.common.config;

// Converts transaction entities to API DTOs.
import ci.architectjuniors.kobapay.transaction.mapper.WalletTransactionMapper;
// Converts user entities to API DTOs.
import ci.architectjuniors.kobapay.user.mapper.UserMapper;
// Converts wallet entities to API DTOs.
import ci.architectjuniors.kobapay.wallet.mapper.WalletMapper;
// Defines application-level beans.
import org.springframework.context.annotation.Bean;
// Marks shared mapper registration as Spring configuration.
import org.springframework.context.annotation.Configuration;

/** Supplies stateless mappers to the user, wallet, and transaction services. */
@Configuration
public class ModuleMapperConfiguration {
    /** Creates the user module mapper bean. */
    @Bean
    public UserMapper userMapper() {
        // Reuses the stateless conversion object across profile requests.
        return new UserMapper();
    }

    /** Creates the wallet module mapper bean. */
    @Bean
    public WalletMapper walletMapper() {
        // Reuses the stateless conversion object across wallet requests.
        return new WalletMapper();
    }

    /** Creates the transaction module mapper bean. */
    @Bean
    public WalletTransactionMapper walletTransactionMapper() {
        // Reuses the stateless conversion object across ledger requests.
        return new WalletTransactionMapper();
    }
}
