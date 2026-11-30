import SwiftUI

struct ContentView: View {
    var body: some View {
        VStack(spacing: 16) {
            Image(systemName: "calendar.badge.clock")
                .font(.system(size: 64))
                .foregroundColor(.blue)

            Text("نوبت‌یار (شیفتینو)")
                .font(.title)
                .bold()

            Text("مدیریت هوشمند شیفت کاری، حقوق و کارکرد")
                .font(.subheadline)
                .foregroundColor(.gray)
        }
        .padding()
    }
}

struct ContentView_Previews: PreviewProvider {
    static var previews: some View {
        ContentView()
    }
}
